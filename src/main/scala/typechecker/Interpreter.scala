package dev.tapeline.eilend
package typechecker

import parser.{EffTyExpr, TyExpr}

def eval(effTyExpr: EffTyExpr): EffRow =
  effTyExpr match
    case EffTyExpr.Empty(_) => EffRow()
    case EffTyExpr.Id(_, id) => EffRow(Set(EffTy(id)))
    case EffTyExpr.Row(_, effs) => EffRow(effs.map(eff => EffTy(eff.id)).toSet)

def evalAndPreserve(effTyExpr: EffTyExpr): TypedEffTyExpr =
  effTyExpr match
    case EffTyExpr.Empty(pos) => TypedEffTyExpr.Empty(pos, EffRow())
    case EffTyExpr.Id(pos, id) => TypedEffTyExpr.Id(pos, EffRow(Set(EffTy(id))), id)
    case EffTyExpr.Row(pos, effs) => TypedEffTyExpr.Row(pos, EffRow(effs.map(eff => EffTy(eff.id)).toSet), effs)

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

def evalAndPreserve(using ctx: CompoundCtx)(tyExpr: TyExpr): Checked[TypedTyExpr] =
  given Pos = tyExpr.pos
  tyExpr match
    case TyExpr.Empty(pos) => ok(TypedTyExpr.Empty(pos, Ty.Bottom))
    case TyExpr.Id(pos, id @ "Unit") => ok(TypedTyExpr.Id(pos, Ty.Unit, id))
    case TyExpr.Id(pos, id @ "Int") => ok(TypedTyExpr.Id(pos, Ty.Int, id))
    case TyExpr.Id(pos, id @ "Bool") => ok(TypedTyExpr.Id(pos, Ty.Bool, id))
    case TyExpr.Id(pos, id @ "Str") => ok(TypedTyExpr.Id(pos, Ty.Str, id))
    case TyExpr.Id(pos, id @ "Float") => ok(TypedTyExpr.Id(pos, Ty.Float, id))
    case TyExpr.Id(pos, id) =>
      requireBoundTy(id).map(real => TypedTyExpr.Id(pos, real, id))

    case TyExpr.Tuple(pos, items) =>
      items.mapM(evalAndPreserve).map { typedItems =>
        val real = Ty.Tuple(typedItems.map(_.real))
        TypedTyExpr.Tuple(pos, real, typedItems)
      }

    case TyExpr.Union(pos, tys) =>
      tys.mapM(evalAndPreserve).map { typedTys =>
        val real = Ty.Union(typedTys.map(_.real))
        TypedTyExpr.Union(pos, real, typedTys)
      }

    case TyExpr.Fn(pos, args, ret, eff) =>
      for
        typedArgs <- args.mapM(evalAndPreserve)
        typedRet <- evalAndPreserve(ret)
        typedEff = evalAndPreserve(eff)
      yield
        val real = Ty.Fn(typedArgs.map(_.real), typedRet.real, eval(eff))
        TypedTyExpr.Fn(pos, real, typedArgs, typedRet, typedEff)

    case TyExpr.Handler(pos, target, inTyExpr, inEffExpr, outTyExpr, outEffExpr) =>
      for
        typedIn <- evalAndPreserve(inTyExpr)
        realInEff = evalAndPreserve(inEffExpr)
        typedOut <- evalAndPreserve(outTyExpr)
        realOutEff = evalAndPreserve(outEffExpr)
      yield
        val real = Ty.Handler(target, typedIn.real, eval(inEffExpr), typedOut.real, eval(outEffExpr))
        TypedTyExpr.Handler(pos, real, target, typedIn, realInEff, typedOut, realOutEff)
