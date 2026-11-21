package dev.tapeline.eilend

trait LangError:
  val message: String
  val pos: Pos


def formatError(src: String, err: LangError) =
  val lines = src.linesIterator.toArray
  val line = s"${err.pos.line} |  ${lines(err.pos.line - 1)}"
  val caretLine = " ".repeat(err.pos.char + (line.length - lines(err.pos.line - 1).length) - 1) + "^"
  s"At L${err.pos.line} C${err.pos.char}:\n$line\n$caretLine\n${err.message}"
