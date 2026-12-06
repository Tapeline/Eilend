package dev.tapeline.eilend
package parser

final case class ProgramDef(fnDefs: Array[FnDef], tyDefs: Array[TyDef], effDefs: Array[EffDef])

final case class FnDef(pos: Pos, name: String, args: Array[ArgDef], ret: TyExpr, eff: EffTyExpr, body: Expr) extends Positionable

final case class TyDef(pos: Pos, name: String, ty: TyExpr)

final case class EffDef(pos: Pos, name: String, ops: Array[OpDef])

final case class OpDef(pos: Pos, name: String, args: Array[ArgDef], ret: TyExpr, eff: EffTyExpr)

final case class ArgDef(pos: Pos, name: String, ty: TyExpr)

enum TyExpr extends Positionable:
  case Empty(pos: Pos)
  case Id(pos: Pos, id: String)
  case Tuple(pos: Pos, items: Array[TyExpr])
  case Union(pos: Pos, tys: Array[TyExpr])
  case Fn(pos: Pos, args: Array[TyExpr], ret: TyExpr, eff: EffTyExpr)
  case Handler(pos: Pos, target: String, inTy: TyExpr, inEff: EffTyExpr, outTy: TyExpr, outEff: EffTyExpr)

enum EffTyExpr extends Positionable:
  case Empty(pos: Pos)
  case Id(pos: Pos, id: String)
  case Row(pos: Pos, effs: Array[EffTyExpr.Id])

enum Expr extends Positionable:
  case Id(pos: Pos, id: String)
  case Seq(pos: Pos, exprs: Array[Expr])
  case VarDecl(pos: Pos, name: String, ty: TyExpr, value: Expr)
  case InferringVarDecl(pos: Pos, name: String, value: Expr)
  case Assign(pos: Pos, name: String, value: Expr)
  case While(pos: Pos, cond: Expr, body: Expr)
  case If(pos: Pos, cond: Expr, trueBranch: Expr, falseBranch: Expr)
  case Do(pos: Pos, effName: String, opName: String, args: Array[Expr])
  case HandlerDecl(pos: Pos, eff: String, inTy: TyExpr, inEff: EffTyExpr, opHandlers: Array[OpHandlerDecl], retHandler: RetHandlerDecl)
  case Handle(pos: Pos, handler: Expr, comp: Expr)
  case Tuple(pos: Pos, items: Array[Expr])
  case Call(pos: Pos, fn: Expr, args: Array[Expr])
  case Unary(pos: Pos, op: UnOp, expr: Expr)
  case Binary(pos: Pos, op: BinOp, lhs: Expr, rhs: Expr)
  case IntV(pos: Pos, value: Int)
  case FloatV(pos: Pos, value: Float)
  case StrV(pos: Pos, value: String)
  case BoolV(pos: Pos, value: Boolean)
  case UnitV(pos: Pos)

final case class OpHandlerDecl(pos: Pos, opName: String, args: Array[String], body: Expr) extends Positionable
final case class RetHandlerDecl(pos: Pos, arg: String, body: Expr) extends Positionable

enum UnOp:
  case NEGATE
  case NOT

enum BinOp:
  case ADD
  case SUB
  case MUL
  case DIV
  case EQ
  case NEQ
  case LT
  case GT
  case LTE
  case GTE
