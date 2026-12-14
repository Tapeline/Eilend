package dev.tapeline.eilend
package typechecker

import parser.{EffTyExpr, TyExpr}

def eval(e: EffTyExpr): TypedEffTyExpr =
  e match
    case e @ EffTyExpr.Empty(_) =>
      e ::: EffRow()

    case e @ EffTyExpr.Id(_, id) =>
      e ::: EffRow(Set(EffTy(id)))

    case e @ EffTyExpr.Row(_, effs) =>
      e ::: EffRow(effs.map(eff => EffTy(eff.id)).toSet)

def eval(using ctx: CompoundCtx)(tyExpr: TyExpr): Checked[TypedTyExpr] =
  given Pos = tyExpr.pos
  tyExpr match
    case t @ TyExpr.Empty(_) => ok(t ::: Ty.Bottom)
    case t @ TyExpr.Id(_, "Unit") => ok(t ::: Ty.Unit)
    case t @ TyExpr.Id(_, "Int") => ok(t ::: Ty.Int)
    case t @ TyExpr.Id(_, "Bool") => ok(t ::: Ty.Bool)
    case t @ TyExpr.Id(_, "Str") => ok(t ::: Ty.Str)
    case t @ TyExpr.Id(_, "Float") => ok(t ::: Ty.Float)
    case t @ TyExpr.Id(_, id) => requireBoundTy(id).map(t ::: _)

    case t @ TyExpr.Tuple(_, items) =>
      items.mapM(eval).map(items => t ::: (Ty.Tuple(items.tys), items))

    case t @ TyExpr.Union(_, items) =>
      items.mapM(eval).map(items => t ::: (Ty.Union(items.tys), items))

    case t @ TyExpr.Fn(_, args, ret, eff) =>
      for
        argsTys <- args.mapM(eval)
        retTy <- eval(ret)
        fnEff = eval(eff)
      yield t ::: (Ty.Fn(argsTys.tys, retTy.real, fnEff.real), argsTys, retTy, fnEff)

    case t @ TyExpr.Handler(_, target, inTyExpr, inEffExpr, outTyExpr, outEffExpr) =>
      for
        inTy <- eval(inTyExpr)
        inEff = eval(inEffExpr)
        outTy <- eval(outTyExpr)
        outEff = eval(outEffExpr)
      yield t ::: (Ty.Handler(target, inTy.real, inEff.real, outTy.real, outEff.real), target, inTy, inEff, outTy, outEff)
 