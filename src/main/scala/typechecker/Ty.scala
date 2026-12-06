package dev.tapeline.eilend
package typechecker

enum Ty:
  case Bottom
  case Unit
  case Int
  case Bool
  case Str
  case Float
  case Var(name: String)
  case Tuple(items: Array[Ty])
  case Union(items: Array[Ty])
  case Fn(args: Array[Ty], ret: Ty, eff: EffRow)
  case Handler(forEff: String, inTy: Ty, inEff: EffRow, outTy: Ty, outEff: EffRow)

  override def toString: String = this match
    case Ty.Bottom => "-"
    case Ty.Unit => "Unit"
    case Ty.Int => "Int"
    case Ty.Bool => "Bool"
    case Ty.Str => "Str"
    case Ty.Float => "Float"
    case Ty.Var(name) => s"<var $name>"
    case Ty.Tuple(items) => items.mkString("(", ",", ")")
    case Ty.Union(items) => items.mkString("(", "|", ")")
    case Ty.Fn(args, ret, eff) => s"(${args.mkString("(", ",", ")")} -> $ret / $eff)"
    case Ty.Handler(forEff, inTy, inEff, outTy, outEff) => "<handler>"

final case class EffRow(effs: Set[EffTy] = Set()):
  def ++(otherRow: EffRow): EffRow =
    EffRow(effs ++ otherRow.effs)

  def +(eff: EffTy): EffRow =
    EffRow(effs + eff)
    
  def -(eff: EffTy): EffRow =
    EffRow(effs - eff)

  override def toString: String = effs.mkString("{", ",", "}")

def noEff: EffRow = EffRow()

final case class EffTy(name: String):
  override def toString: String = name

final case class Eff(name: String, ops: Array[EffOp]):
  override def toString: String = s"effect $name = ${ops.mkString(" | ")}"

final case class EffOp(name: String, args: Array[Ty], ret: Ty, eff: EffRow):
  override def toString: String = s"op $name(${args.mkString(",")}) -> $ret / $eff"

final case class Comp(ty: Ty, eff: EffRow = EffRow()):
  override def toString: String = s"$ty / $eff"

