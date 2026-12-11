package dev.tapeline.eilend

import lexer.Lexer
import parser.{runParser, Expr, UnOp, BinOp}
import compiler.{VisitorState, EmitterState, compileTerm}
import typechecker.typecheckProgram

import scala.io.Source

@main
def main(): Unit =
  given VisitorState = VisitorState(Pos(0, 0, 0))
  given EmitterState = EmitterState()
  pprint.pprintln(compileTerm(Expr.Unary(Pos(0,0,0), UnOp.NEGATE, Expr.IntV(Pos(0,0,0), 2))))
  pprint.pprintln(compileTerm(Expr.Binary(Pos(0,0,0), BinOp.ADD, Expr.IntV(Pos(0,0,0), 4), Expr.IntV(Pos(0,0,0), 3))))
//  val source = Source.fromFile("test2.eil")
//  val content: String = try source.mkString finally source.close()
//  readProgram(content) match
//    case Right((prog, ctx)) =>
//      pprint.pprintln(prog)
//      println(ctx.toString)
//    case Left(exc) =>
//      println(formatError(content, exc))


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
    program <- runParser(tokens)
    tyCtx <- typecheckProgram(program)
  yield (program, tyCtx)
