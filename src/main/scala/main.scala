package dev.tapeline.eilend

import scala.io.Source
import dev.tapeline.eilend.lexer.Lexer

@main
def main(): Unit =
  val source = Source.fromFile("test1.eil")
  val content: String = try source.mkString finally source.close()
  readProgram(content) match
    case Right(tokens) => tokens.foreach(println)
    case Left(exc) => println(exc)


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
  yield tokens
