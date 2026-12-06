package dev.tapeline.eilend

import lexer.Lexer
import parser.runParser
import typechecker.typecheckProgram

import scala.io.Source

@main
def main(): Unit =
  val source = Source.fromFile("test4.eil")
  val content: String = try source.mkString finally source.close()
  readProgram(content) match
    case Right((prog, ctx)) =>
      pprint.pprintln(prog)
      println(ctx.toString)
    case Left(exc) =>
      println(formatError(content, exc))


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
    program <- runParser(tokens)
    tyCtx <- typecheckProgram(program)
  yield (program, tyCtx)
