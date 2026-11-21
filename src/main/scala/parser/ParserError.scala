package dev.tapeline.eilend
package parser

final case class ParserError(pos: Pos, message: String) extends LangError

