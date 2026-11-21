package dev.tapeline.eilend

import lexer.Lexer
import parser.runParser
import typechecker.typecheckProgram

import scala.io.Source

@main
def main(): Unit =
  val source = Source.fromFile("test2.eil")
  val content: String = try source.mkString finally source.close()
  readProgram(content) match
    case Right((prog, ctx)) =>
      pprint.pprintln(prog)
      pprint.pprintln(ctx.fns.items)
      pprint.pprintln(ctx.effs.items)
    case Left(exc) => println(formatError(content, exc))


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
    program <- runParser(tokens)
    tyCtx <- typecheckProgram(program)
  yield (program, tyCtx)
