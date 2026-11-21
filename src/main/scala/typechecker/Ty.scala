package dev.tapeline.eilend
package typechecker

enum Ty:
  case Bottom
  case Int
  case Bool
  case Str
  case Float
  case Tuple(items: Array[Ty])
  case Union(items: Array[Ty])
  case Fn(args: Array[Ty], ret: Ty, eff: EffRow)

final case class EffRow(effs: Array[EffTy])
final case class EffTy(name: String)
