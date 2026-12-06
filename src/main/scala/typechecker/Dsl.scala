package dev.tapeline.eilend
package typechecker

def ok[T](t: T): Checked[T] = Right(t)
def fail[T](using pos: Pos)(msg: String): Checked[T] = Left(TypeError(pos, msg))

extension (comps: Array[Comp])
  def unitedEff: EffRow = comps.collect(_.eff).foldLeft(EffRow())((row, x) => row ++ x)
  def tys: Array[Ty] = comps.collect(_.ty)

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

extension [T] (using pos: Pos)(t: Checked[T]) infix def assuredThat (f: T => Checked[_]): Checked[T] =
  t.flatMap(tVal => f(tVal).map(_ => tVal))
