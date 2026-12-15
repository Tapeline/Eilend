package dev.tapeline.eilend
package typechecker

import parser.{EffTyExpr, TyExpr, Expr, UnOp, BinOp}

import dev.tapeline.eilend

def ok[T](t: T): Checked[T] = Right(t)
def fail[T](using pos: Pos)(msg: String): Checked[T] = Left(TypeError(pos, msg))

extension (comps: Array[Comp])
  def unitedEff: EffRow = comps.collect(_.eff).foldLeft(EffRow())((row, x) => row ++ x)
  def tys: Array[Ty] = comps.collect(_.ty)

extension (comps: Array[TypedExpr])
  def unitedEff: EffRow = comps.collect(_.real).unitedEff
  def tys: Array[Ty] = comps.collect(_.real).tys

extension (ts: Array[TypedTyExpr]) def tys: Array[Ty] = ts.map(_.real)

def requireBoundVal(using ctx: CompoundCtx, pos: Pos)(name: String): Checked[Ty] =
  ctx.vals.tryFind(name) match
    case Some(value) => Right(value)
    case None => fail(s"name $name is undefined")

def requireBoundTy(using ctx: CompoundCtx, pos: Pos)(name: String): Checked[Ty] =
  ctx.tys.tryFind(name) match
    case Some(value) => Right(value)
    case None => fail(s"type $name is undefined")

def requireBoundEff(using ctx: CompoundCtx, pos: Pos)(name: String): Checked[Eff] =
  ctx.effs.tryFind(name) match
    case Some(value) => Right(value)
    case None => fail(s"effect $name is undefined")

def requireUnboundVal(using ctx: CompoundCtx, pos: Pos)(name: String): Checked[String] =
  ctx.vals.tryFind(name) match
    case Some(_) => fail(s"name $name is already defined")
    case None => Right(name)

def requireDefinedEffOp(using pos: Pos)(eff: Eff, opName: String): Checked[EffOp] =
  eff.ops.find(_.name == opName) match
    case Some(value) => ok(value)
    case None => fail(s"operation $opName is not defined on ${eff.name}")

def requireFnTy(using pos: Pos)(ty: Ty): Checked[Ty.Fn] =
  ty match
    case fn: Ty.Fn => ok(fn)
    case _ => fail(s"$ty is not a function")

def requireHandlerTy(using pos: Pos)(ty: Ty): Checked[Ty.Handler] =
  ty match
    case h: Ty.Handler => ok(h)
    case _ => fail(s"$ty is not a handler")

extension (t1: Ty)
  infix def shouldBeSubtypeOf(using pos: Pos)(t2: Ty): Checked[Ty] =
    if t1 <= t2 then ok(t1) else fail(s"expected $t1 <: $t2")

  infix def shouldBeEquivTo(using pos: Pos)(t2: Ty): Checked[Ty] =
    if t1 === t2 then ok(t1) else fail(s"expected $t1 ≡ $t2")

  def /(effRow: EffRow): Comp =
    Comp(t1, effRow)

extension (e1: EffRow)
  infix def shouldBeSubsetOf(using pos: Pos)(e2: EffRow): Checked[(EffRow, EffRow)] =
    if e1 <= e2 then ok((e1, e2)) else fail(s"expected $e1 ⊆ $e2")

extension [T](using pos: Pos)(t: Checked[T]) infix def assuredThat(f: T => Checked[_]): Checked[T] =
  t.flatMap(tVal => f(tVal).map(_ => tVal))

extension (e: EffTyExpr.Empty) def :::(row: EffRow): TypedEffTyExpr.Empty =
  TypedEffTyExpr.Empty(e.pos, row)

extension (e: EffTyExpr.Id) def :::(row: EffRow): TypedEffTyExpr.Id =
  TypedEffTyExpr.Id(e.pos, row, e.id)

extension (e: EffTyExpr.Row) def :::(row: EffRow): TypedEffTyExpr.Row =
  TypedEffTyExpr.Row(e.pos, row, e.effs.map(id => id ::: EffRow(Set(EffTy(id.id)))))

extension (e: TyExpr.Empty) def :::(ty: Ty): TypedTyExpr.Empty =
  TypedTyExpr.Empty(e.pos, ty)

extension (e: TyExpr.Id) def :::(ty: Ty): TypedTyExpr.Id =
  TypedTyExpr.Id(e.pos, ty, e.id)

extension (e: TyExpr.Tuple) def :::(p: (Ty, Array[TypedTyExpr])): TypedTyExpr.Tuple =
  TypedTyExpr.Tuple(e.pos, p._1, p._2)

extension (e: TyExpr.Union) def :::(p: (Ty, Array[TypedTyExpr])): TypedTyExpr.Union =
  TypedTyExpr.Union(e.pos, p._1, p._2)

extension (e: TyExpr.Fn) def :::(p: (Ty, Array[TypedTyExpr], TypedTyExpr, TypedEffTyExpr)): TypedTyExpr.Fn =
  TypedTyExpr.Fn(e.pos, p._1, p._2, p._3, p._4)

extension (e: TyExpr.Handler) def :::(p: (Ty, String, TypedTyExpr, TypedEffTyExpr, TypedTyExpr, TypedEffTyExpr)): TypedTyExpr.Handler =
  TypedTyExpr.Handler(e.pos, p._1, p._2, p._3, p._4, p._5, p._6)

extension (e: Expr.Id) def :::(real: Comp): TypedExpr.Id =
  TypedExpr.Id(e.pos, real, e.id)

extension (e: Expr.Seq) def :::(p: (Comp, Array[TypedExpr])): TypedExpr.Seq =
  TypedExpr.Seq(e.pos, p._1, p._2)

extension (e: Expr.VarDecl) def :::(p: (Comp, String, TypedTyExpr, TypedExpr)): TypedExpr.VarDecl =
  TypedExpr.VarDecl(e.pos, p._1, p._2, p._3, p._4)

extension (e: Expr.InferringVarDecl) def :::(p: (Comp, String, TypedExpr)): TypedExpr.InferringVarDecl =
  TypedExpr.InferringVarDecl(e.pos, p._1, p._2, p._3)

extension (e: Expr.Assign) def :::(p: (Comp, String, TypedExpr)): TypedExpr.Assign =
  TypedExpr.Assign(e.pos, p._1, p._2, p._3)

extension (e: Expr.While) def :::(p: (Comp, TypedExpr, TypedExpr)): TypedExpr.While =
  TypedExpr.While(e.pos, p._1, p._2, p._3)

extension (e: Expr.If) def :::(p: (Comp, TypedExpr, TypedExpr, TypedExpr)): TypedExpr.If =
  TypedExpr.If(e.pos, p._1, p._2, p._3, p._4)

extension (e: Expr.Do) def :::(p: (Comp, String, String, Array[TypedExpr])): TypedExpr.Do =
  TypedExpr.Do(e.pos, p._1, p._2, p._3, p._4)

extension (e: Expr.HandlerDecl)
  def :::(p: (
    Comp, String, TypedTyExpr, TypedEffTyExpr, Array[TypedOpHandlerDecl], TypedRetHandlerDecl
  )): TypedExpr.HandlerDecl =
    TypedExpr.HandlerDecl(e.pos, p._1, p._2, p._3, p._4, p._5, p._6)

extension (e: Expr.Handle) def :::(p: (Comp, TypedExpr, TypedExpr)): TypedExpr.Handle =
  TypedExpr.Handle(e.pos, p._1, p._2, p._3)

extension (e: Expr.Tuple) def :::(p: (Comp, Array[TypedExpr])): TypedExpr.Tuple =
  TypedExpr.Tuple(e.pos, p._1, p._2)

extension (e: Expr.Call) def :::(p: (Comp, TypedExpr, Array[TypedExpr])): TypedExpr.Call =
  TypedExpr.Call(e.pos, p._1, p._2, p._3)

extension (e: Expr.Unary) def :::(p: (Comp, UnOp, TypedExpr)): TypedExpr.Unary =
  TypedExpr.Unary(e.pos, p._1, p._2, p._3)

extension (e: Expr.Binary) def :::(p: (Comp, BinOp, TypedExpr, TypedExpr)): TypedExpr.Binary =
  TypedExpr.Binary(e.pos, p._1, p._2, p._3, p._4)

extension (e: Expr.IntV) def :::(real: Comp): TypedExpr.IntV =
  TypedExpr.IntV(e.pos, real, e.value)

extension (e: Expr.FloatV) def :::(real: Comp): TypedExpr.FloatV =
  TypedExpr.FloatV(e.pos, real, e.value)

extension (e: Expr.StrV) def :::(real: Comp): TypedExpr.StrV =
  TypedExpr.StrV(e.pos, real, e.value)

extension (e: Expr.BoolV) def :::(real: Comp): TypedExpr.BoolV =
  TypedExpr.BoolV(e.pos, real, e.value)

extension (e: Expr.UnitV) def :::(real: Comp): TypedExpr.UnitV =
  TypedExpr.UnitV(e.pos, real)
