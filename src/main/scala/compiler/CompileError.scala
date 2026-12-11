package dev.tapeline.eilend
package compiler

final case class CompileError(pos: Pos, message: String) extends LangError

type Compiled[+T] = Either[CompileError, T]
