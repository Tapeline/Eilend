package dev.tapeline.eilend
package typechecker

final case class TypeError(pos: Pos, message: String) extends LangError

type Checked[T] = Either[TypeError, T]
type CheckedTy = Checked[Ty]
type CheckedComp = Checked[Comp]
