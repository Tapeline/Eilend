package dev.tapeline.eilend
package lexer

final case class LexerError(pos: Pos, message: String) extends LangError

