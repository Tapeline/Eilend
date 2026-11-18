package dev.tapeline.eilend
package parser

import lexer.Token

import scala.collection.mutable.ArrayBuffer
import scala.reflect.ClassTag


enum ParseResult[+T]:
  case Success(result: T, newSrc: OffsetSource)
  case Failure(message: String, pos: Pos)


final case class OffsetSource(src: Array[Token], i: Int):
  def hasMore(n: Int): Boolean =
    i + n <= src.length

  def consumeOne: (Token, OffsetSource) =
    (src(i), OffsetSource(src, i + 1))

  def consume(n: Int): (Array[Token], OffsetSource) =
    (src.slice(i, i + n), OffsetSource(src, i + n))

  def pos: Pos =
    if hasMore(1) then src(i).pos else src.last.pos


trait Parser[+T]:
  def parse(input: OffsetSource): ParseResult[T]

def pure[T](v: T): Parser[T] =
  input => ParseResult.Success(v, input)


object Parser:
  extension [A](self: Parser[A])
    def map[B](f: A => B): Parser[B] =
      input => self.parse(input) match
        case ParseResult.Success(result, newSrc) =>
          ParseResult.Success(f(result), newSrc)
        case ParseResult.Failure(msg, pos) =>
          ParseResult.Failure(msg, pos)

    def ^^[B](f: A => B): Parser[B] =
      self.map(f)

    def flatMap[B](f: A => Parser[B]): Parser[B] =
      input => self.parse(input) match
        case ParseResult.Success(result, newSrc) =>
          f(result).parse(newSrc)
        case ParseResult.Failure(msg, pos) =>
          ParseResult.Failure(msg, pos)

    def -+>[B](b: Parser[B]): Parser[(A, B)] =
      for
        resA <- self
        resB <- b
      yield (resA, resB)

    def <|>[B](b: Parser[B]): Parser[A | B] =
      input => self.parse(input) match
        case ParseResult.Success(result, newSrc) =>
          ParseResult.Success(result, newSrc)
        case ParseResult.Failure(_, _) =>
          b.parse(input)

    def -/>[B](b: Parser[B]): Parser[B] =
      (self -+> b).map((_, resB) => resB)

    def </-[B](b: Parser[B]): Parser[A] =
      (self -+> b).map((resA, _) => resA)

    def <|?(otherwise: A): Parser[A] =
      self <|> pure(otherwise)


def ok[T](v: T, next: OffsetSource): ParseResult[T] =
  ParseResult.Success(v, next)

def ok[T](v: T): Parser[T] =
  input => ok(v, input)

def fail[T](msg: String, pos: Pos): ParseResult[T] =
  ParseResult.Failure(msg, pos)

def fail[T](msg: String): Parser[T] =
  input => fail(msg, input.pos)

val anytok: Parser[Token] =
  input =>
    if input.hasMore(1) then
      val (tok, next) = input.consumeOne
      ok(tok, next)
    else
      fail(s"Wanted any token, but got end of input", input.pos)

def tok[T <: Token](using ct: ClassTag[T]): Parser[T] =
  input => anytok.parse(input) match
    case ParseResult.Success(result, newSrc) =>
      result match
        case t: T => ok(t, newSrc)
        case _ => fail(s"Wanted $ct, but got $result", input.pos)
    case ParseResult.Failure(message, pos) =>
      fail(message, pos)

def kw(word: String): Parser[Token] =
  input => anytok.parse(input) match
    case ParseResult.Success(Token.KEYWORD(pos, kw), newSrc) =>
      if word == kw then ok(Token.KEYWORD(pos, word), newSrc)
      else fail(s"Wanted keyword $word, but got keyword $kw", input.pos)
    case ParseResult.Success(somethingElse, newSrc) =>
      fail(s"Wanted keyword $word, but got $somethingElse", input.pos)
    case ParseResult.Failure(message, pos) =>
      fail(message, pos)

def zeroOrMore[T](using ct: ClassTag[T])(p: Parser[T]): Parser[Array[T]] =
  input =>
    var src = input
    val ts = ArrayBuffer[T]()
    var canBeFound = true
    while canBeFound do
      p.parse(src) match
        case ParseResult.Success(result, newSrc) =>
          ts.addOne(result)
          src = newSrc
        case ParseResult.Failure(message, pos) =>
          canBeFound = false
    ok(ts.toArray, src)

def oneOrMore[T](using ct: ClassTag[T])(p: Parser[T]): Parser[Array[T]] =
  input =>
    zeroOrMore(p).parse(input) match
      case ParseResult.Success(result, newSrc) =>
        if result.length == 0 then fail(s"Wanted at least one of $p, but did not found any", input.pos)
        else ParseResult.Success(result, newSrc)
      case ParseResult.Failure(message, pos) =>
        ParseResult.Failure(message, pos)

def zeroOrMoreSeparatedBy[T, SepT](using ct: ClassTag[T])(p: Parser[T], s: Parser[SepT]): Parser[Array[T]] =
  input =>
    var src = input
    val ts = ArrayBuffer[T]()
    var maybeHasMore = true
    var definetlyNoMore = false
    while maybeHasMore && !definetlyNoMore do
      maybeHasMore = false
      p.parse(src) match
        case ParseResult.Success(result, newSrc) =>
          ts.addOne(result)
          src = newSrc
        case ParseResult.Failure(message, pos) =>
          definetlyNoMore = true
      s.parse(src) match
        case ParseResult.Success(result, newSrc) =>
          src = newSrc
          maybeHasMore = true
        case ParseResult.Failure(message, pos) =>
          definetlyNoMore = true
    ok(ts.toArray, src)

def oneOrMoreSeparatedBy[T, SepT]
(using ct: ClassTag[T], sepCt: ClassTag[SepT])
(p: Parser[T], s: Parser[SepT]): Parser[Array[T]]
=
  zeroOrMoreSeparatedBy[T, SepT](p, s).flatMap(result =>
    if result.length < 1 then fail(s"Expected 1 or more $ct separated by $sepCt") else ok(result)
  )

def twoOrMoreSeparatedBy[T, SepT]
(using ct: ClassTag[T], sepCt: ClassTag[SepT])
(p: Parser[T], s: Parser[SepT]): Parser[Array[T]]
=
  zeroOrMoreSeparatedBy[T, SepT](p, s).flatMap(result =>
    if result.length < 2 then fail(s"Expected 2 or more $ct separated by $sepCt") else ok(result)
  )

def defer[A](p: => Parser[A]): Parser[A] =
  lazy val m = p
  input => m.parse(input)
