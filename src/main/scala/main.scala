package dev.tapeline.eilend

import lexer.Lexer
import parser.runParser
import typechecker.typecheckProgram
import compiler.{EmitterState, VisitorState, compileProgram}
import lab.LabWindow

import scala.io.Source

@main
def main(): Unit =
  val source = Source.fromFile("test2.eil")
  val content: String = try source.mkString finally source.close()
  runLab(content)
  return
  readProgram(content) match
    case Right((tokens, ast, typedAst, prog)) =>
      pprint.pprintln(prog)
    case Left(exc) =>
      println(formatError(content, exc))


private def readProgram(src: String) =
  for
    tokens <- Lexer(src).scan
    ast <- runParser(tokens)
    typedAst <- typecheckProgram(ast)
    vm <- compileProgram(typedAst)
  yield (tokens, ast, typedAst, vm)


private def runLab(content: String) =
  LabWindow.create(w =>
    Lexer(content).scan match {
      case Left(err) => w.showErrors(content, Some(err))
      case Right(tokens) =>
        w.showTokens(content, tokens)
        runParser(tokens) match {
          case Left(err) => w.showErrors(content, Some(err))
          case Right(ast) =>
            typecheckProgram(ast) match {
              case Left(err) => w.showErrors(content, Some(err))
              case Right(typedAst) =>
                w.showTypedAst(typedAst)
                w.showErrors(content, None)
            }
        }
    }
  )
