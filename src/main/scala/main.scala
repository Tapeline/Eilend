package dev.tapeline.eilend

import lexer.Lexer
import parser.runParser
import typechecker.typecheckProgram

import dev.tapeline.eilend.lab.{TokensViewer, TypedAstViewer}

import scala.io.Source

@main
def main(): Unit =
  val source = Source.fromFile("test2.eil")
  val content: String = try source.mkString finally source.close()
  readProgram(content) match
    case Right((tokens, ast, typedAst)) =>
      pprint.pprintln(typedAst)
      TokensViewer.show(content, tokens)
      TypedAstViewer.show(typedAst)
    case Left(exc) =>
      println(formatError(content, exc))


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
    ast <- runParser(tokens)
    typedAst <- typecheckProgram(ast)
  yield (tokens, ast, typedAst)
