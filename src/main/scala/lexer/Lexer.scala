package dev.tapeline.eilend
package lexer

import scala.annotation.tailrec
import scala.collection.mutable.ArrayBuffer

class Lexer(src: String):
  private val tokens = ArrayBuffer[Token]()
  private var i = 0
  private var start = 0
  private var line = 1
  private var char = 1
  private var charStart = 1

  private def resetState(): Unit =
    tokens.clear()
    i = 0
    start = 0
    line = 1
    char = 1
    charStart = 1

  private def atEnd = i >= src.length

  private def pos = Pos(start, i - start, line, charStart)
  private def realPos = Pos(i, i - start, line, char)

  private def lexeme = src.substring(start, i)

  private def reset(): Unit =
    start = i
    charStart = char

  private def incLine(): Unit =
    line += 1
    char = 1
    charStart = 1
    reset()

  private def next =
    i += 1
    char += 1
    src(i - 1)

  private def peekIs(c: Char) =
    !atEnd && peek == c

  private def peek = src(i)

  private def peek1 = if i + 1 < src.length then src(i + 1) else '\u0000'

  private def add(tok: Token): Unit =
    tokens.addOne(tok)
    reset()

  private def ok = Right(())

  private def error(message: String) = Left(LexerError(realPos, message))

  def scan: Either[LexerError, Array[Token]] =
    resetState()
    for
      _ <- scanLoop()
    yield tokens.toArray

  @tailrec
  private def scanLoop(): Either[LexerError, Unit] =
    if atEnd then ok
    else scanChar() match
      case Right(_) => scanLoop()
      case Left(err) => Left(err)

  private def scanChar(): Either[LexerError, Unit] =
    next match
      case '\n' => incLine(); ok
      case '\r' | ' ' | '\t' => reset(); ok
      case '#' => scanComment(); ok

      case '(' => add(Token.LPAR(pos)); ok
      case ')' => add(Token.RPAR(pos)); ok
      case '[' => add(Token.LBRACKET(pos)); ok
      case ']' => add(Token.RBRACKET(pos)); ok
      case '{' => add(Token.LBRACE(pos)); ok
      case '}' => add(Token.RBRACE(pos)); ok

      case ':' => add(Token.COLON(pos)); ok
      case '.' => add(Token.DOT(pos)); ok
      case '/' => add(Token.SLASH(pos)); ok
      case '+' => add(Token.PLUS(pos)); ok
      case '*' => add(Token.STAR(pos)); ok
      case ',' => add(Token.COMMA(pos)); ok
      case '|' => add(Token.PIPE(pos)); ok

      case '!' if peekIs('=') => next; add(Token.NEQ(pos)); ok
      case '!' => add(Token.BANG(pos)); ok

      case '>' if peekIs('=') => next; add(Token.GTE(pos)); ok
      case '>' => add(Token.GT(pos)); ok

      case '<' if peekIs('=') => next; add(Token.GTE(pos)); ok
      case '<' => add(Token.GT(pos)); ok

      case '=' if peekIs('=') => next; add(Token.EQ(pos)); ok
      case '=' => add(Token.ASSIGN(pos)); ok

      case '-' if peekIs('>') => next; add(Token.ARROW(pos)); ok
      case '-' => add(Token.MINUS(pos)); ok

      case '"' => scanString()

      case c if c.isDigit => scanNumber()

      case c if c.isLetter || c == '_' => scanWord(); ok

      case c => error(s"Unexpected character $c")

  private def scanString(): Either[LexerError, Unit] =
    var stringEnded = false
    var isEscaping = false
    val sb = StringBuilder()
    while !atEnd && !stringEnded do
      if isEscaping then
        peek match
          case '\\' => sb.append('\\')
          case '"' => sb.append('"')
          case c => sb.append(c)
        isEscaping = false
      else
        peek match
          case '\\' => isEscaping = true
          case '"' => stringEnded = true
          case c => sb.append(c)
          next
    add(Token.STRING(pos, sb.toString)); ok

  private def scanNumber(): Either[LexerError, Unit] =
    var isFloat = false
    var numberEnded = false
    while !atEnd && !isFloat && !numberEnded do
      if peek == '.' && peek1.isDigit then
        isFloat = true
        next
      else if !peek.isDigit then numberEnded = true
      else next
    if isFloat then
      while !atEnd && !numberEnded do
        if !peek.isDigit then numberEnded = true
        else next
      try
        add(Token.FLOAT(pos, lexeme.toFloat)); ok
      catch
        case nfe: NumberFormatException => error(nfe.toString)
    else
      try
        add(Token.INT(pos, lexeme.toInt)); ok
      catch
        case nfe: NumberFormatException => error(nfe.toString)

  private def scanWord(): Unit =
    var wordEnded = false
    while !atEnd && !wordEnded do
      if !peek.isLetterOrDigit && peek != '_' then wordEnded = true
      else next
    lexeme match
      case "true" => add(Token.BOOL(pos, true))
      case "false" => add(Token.BOOL(pos, false))
      case kw if KEYWORDS.contains(lexeme) => add(Token.KEYWORD(pos, kw))
      case id => add(Token.ID(pos, id))

  private def scanComment(): Unit =
    var commentEnded = false
    while !atEnd && !commentEnded do
      if peek == '\n' then commentEnded = true
      else next
    next
    incLine()
    reset()
