package dev.tapeline.eilend
package lexer

enum Token extends Positionable:
  case LPAR(pos: Pos)
  case RPAR(pos: Pos)
  case LBRACKET(pos: Pos)
  case RBRACKET(pos: Pos)
  case LBRACE(pos: Pos)
  case RBRACE(pos: Pos)

  case ASSIGN(pos: Pos)
  case COLON(pos: Pos)
  case DOT(pos: Pos)
  case ARROW(pos: Pos)
  case BANG(pos: Pos)
  case SLASH(pos: Pos)
  case PLUS(pos: Pos)
  case MINUS(pos: Pos)
  case STAR(pos: Pos)
  case PIPE(pos: Pos)
  case COMMA(pos: Pos)

  case GT(pos: Pos)
  case GTE(pos: Pos)
  case LT(pos: Pos)
  case LTE(pos: Pos)
  case EQ(pos: Pos)
  case NEQ(pos: Pos)

  case KEYWORD(pos: Pos, word: String)
  case ID(pos: Pos, id: String)
  case INT(pos: Pos, value: Int)
  case FLOAT(pos: Pos, value: Float)
  case STRING(pos: Pos, value: String)
  case BOOL(pos: Pos, value: Boolean)

  override def toString: String = getClass.getSimpleName

val KEYWORDS = Set(
  "type",
  "fn",
  "effect",
  "var",
  "if",
  "then",
  "else",
  "while",
  "do",
  "op",
  "on",
  "with",
  "unit",
)
