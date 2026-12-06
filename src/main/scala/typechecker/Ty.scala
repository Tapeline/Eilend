package dev.tapeline.eilend
package typechecker

enum Ty:
  case Bottom
  case Unit
  case Int
  case Bool
  case Str
  case Float
  case Tuple(items: Array[Ty])
  case Union(items: Array[Ty])
  case Fn(args: Array[Ty], ret: Ty, eff: EffRow)
  case Handler(forEff: String, inTy: Ty, inEff: EffRow, outTy: Ty, outEff: EffRow)

final case class EffRow(effs: Set[EffTy] = Set()):
  def ++(otherRow: EffRow): EffRow =
    EffRow(effs ++ otherRow.effs)

  def +(eff: EffTy): EffRow =
    EffRow(effs + eff)

def noEff: EffRow = EffRow()

final case class EffTy(name: String)

final case class Eff(name: String, ops: Array[EffOp])
final case class EffOp(name: String, args: Array[Ty], ret: Ty, eff: EffRow)

final case class Comp(ty: Ty, eff: EffRow = EffRow())
