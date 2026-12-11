package dev.tapeline.eilend
package typechecker

import parser.{EffTyExpr, TyExpr}

def eval(effTyExpr: EffTyExpr): EffRow =
  effTyExpr match
    case EffTyExpr.Empty(_) => EffRow()
    case EffTyExpr.Id(_, id) => EffRow(Set(EffTy(id)))
    case EffTyExpr.Row(_, effs) => EffRow(effs.map(eff => EffTy(eff.id)).toSet)

def eval(using ctx: CompoundCtx)(tyExpr: TyExpr): Checked[Ty] =
  given Pos = tyExpr.pos
  tyExpr match
    case TyExpr.Empty(_) => ok(Ty.Bottom)
    case TyExpr.Id(_, "Unit") => ok(Ty.Unit)
    case TyExpr.Id(_, "Int") => ok(Ty.Int)
    case TyExpr.Id(_, "Bool") => ok(Ty.Bool)
    case TyExpr.Id(_, "Str") => ok(Ty.Str)
    case TyExpr.Id(_, "Float") => ok(Ty.Float)
    case TyExpr.Id(_, id) => requireBoundTy(id)

    case TyExpr.Tuple(_, items) => items.mapM(eval).map(Ty.Tuple.apply)
    case TyExpr.Union(_, tys) => tys.mapM(eval).map(Ty.Union.apply)

    case TyExpr.Fn(_, args, ret, eff) =>
      for
        argsTys <- args.mapM(eval)
        retTy <- eval(ret)
        fnEff = eval(eff)
      yield Ty.Fn(argsTys, retTy, fnEff)

    case TyExpr.Handler(_, target, inTyExpr, inEffExpr, outTyExpr, outEffExpr) =>
      for
        inTy <- eval(inTyExpr)
        inEff = eval(inEffExpr)
        outTy <- eval(outTyExpr)
        outEff = eval(outEffExpr)
      yield Ty.Handler(target, inTy, inEff, outTy, outEff)
