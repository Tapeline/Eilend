package dev.tapeline.eilend
package typechecker

import parser.{UnOp, BinOp}

trait Compd:
  val real: Comp

trait Typed:
  val real: Ty

trait EffTyped:
  val real: EffRow

final case class TypedProgramDef(
  fnDefs: Array[TypedFnDef],
  tyDefs: Array[TypedTyDef],
  effDefs: Array[TypedEffDef]
)

final case class TypedFnDef(
  pos: Pos,
  real: Ty,
  name: String,
  args: Array[TypedArgDef],
  ret: TypedTyExpr,
  eff: TypedEffTyExpr,
  body: TypedExpr
) extends Positionable, Typed

final case class TypedTyDef(pos: Pos, name: String, ty: TypedTyExpr)

final case class TypedEffDef(pos: Pos, name: String, ops: Array[TypedOpDef])

final case class TypedOpDef(
  pos: Pos,
  name: String,
  args: Array[TypedArgDef],
  ret: TypedTyExpr,
  eff: TypedEffTyExpr
)

final case class TypedArgDef(pos: Pos, name: String, ty: TypedTyExpr)

enum TypedTyExpr extends Positionable, Typed:
  case Empty(pos: Pos, real: Ty)
  case Id(pos: Pos, real: Ty, id: String)
  case Tuple(pos: Pos, real: Ty, items: Array[TypedTyExpr])
  case Union(pos: Pos, real: Ty, tys: Array[TypedTyExpr])
  case Fn(pos: Pos, real: Ty, args: Array[TypedTyExpr], ret: TypedTyExpr, eff: TypedEffTyExpr)
  case Handler(pos: Pos, real: Ty, target: String, inTy: TypedTyExpr, inEff: TypedEffTyExpr, outTy: TypedTyExpr, outEff: TypedEffTyExpr)

enum TypedEffTyExpr extends Positionable, EffTyped:
  case Empty(pos: Pos, real: EffRow)
  case Id(pos: Pos, real: EffRow, id: String)
  case Row(pos: Pos, real: EffRow, effs: Array[TypedEffTyExpr.Id])

enum TypedExpr extends Positionable, Compd:
  case Id(pos: Pos, real: Comp, id: String)
  case Seq(pos: Pos, real: Comp, exprs: Array[TypedExpr])
  case VarDecl(pos: Pos, real: Comp, name: String, ty: TypedTyExpr, value: TypedExpr)
  case InferringVarDecl(pos: Pos, real: Comp, name: String, value: TypedExpr)
  case Assign(pos: Pos, real: Comp, name: String, value: TypedExpr)
  case While(pos: Pos, real: Comp, cond: TypedExpr, body: TypedExpr)
  case If(pos: Pos, real: Comp, cond: TypedExpr, trueBranch: TypedExpr, falseBranch: TypedExpr)
  case Do(pos: Pos, real: Comp, effName: String, opName: String, args: Array[TypedExpr])
  case HandlerDecl(pos: Pos, real: Comp, eff: String, inTy: TypedTyExpr, inEff: TypedEffTyExpr, opHandlers: Array[TypedOpHandlerDecl], retHandler: TypedRetHandlerDecl)
  case Handle(pos: Pos, real: Comp, handler: TypedExpr, comp: TypedExpr)
  case Tuple(pos: Pos, real: Comp, items: Array[TypedExpr])
  case Call(pos: Pos, real: Comp, fn: TypedExpr, args: Array[TypedExpr])
  case Unary(pos: Pos, real: Comp, op: UnOp, expr: TypedExpr)
  case Binary(pos: Pos, real: Comp, op: BinOp, lhs: TypedExpr, rhs: TypedExpr)
  case IntV(pos: Pos, real: Comp, value: Int)
  case FloatV(pos: Pos, real: Comp, value: Float)
  case StrV(pos: Pos, real: Comp, value: String)
  case BoolV(pos: Pos, real: Comp, value: Boolean)
  case UnitV(pos: Pos, real: Comp)

final case class TypedOpHandlerDecl(pos: Pos, opName: String, args: Array[String], body: TypedExpr) extends Positionable

final case class TypedRetHandlerDecl(pos: Pos, arg: String, body: TypedExpr) extends Positionable

