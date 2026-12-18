package dev.tapeline.eilend
package parser

final case class ParserError(
  pos: Pos,
  message: String,
  trace: List[String],
  committed: Boolean
) extends LangError
