package dev.tapeline.eilend
package typechecker

import parser.{Expr, UnOp, BinOp}

def typeof(using ctx: CompoundCtx)(term: Expr): Checked[Comp] =
  given Pos = term.pos
  term match
    case Expr.IntV(_, _) => ok(Ty.Int / noEff)
    case Expr.FloatV(_, _) => ok(Ty.Float / noEff)
    case Expr.StrV(_, _) => ok(Ty.Str / noEff)
    case Expr.BoolV(_, _) => ok(Ty.Bool / noEff)
    case Expr.UnitV(_) => ok(Ty.Unit / noEff)
    case Expr.Tuple(_, xs) =>
      xs.mapM(typeof).map(comps => Ty.Tuple(comps.tys) / comps.unitedEff)

    case Expr.If(_, xCond, x1, x2) =>
      for
        compCond <- typeof(xCond) assuredThat (c => c.ty shouldBeSubtypeOf Ty.Bool)
        comp1 <- typeof(x1)
        comp2 <- typeof(x2)
      yield union(comp1.ty, comp2.ty) / (comp1.eff ++ comp2.eff)

    case Expr.While(_, xCond, xBody) =>
      for
        compCond <- typeof(xCond) assuredThat (c => c.ty shouldBeSubtypeOf Ty.Bool)
        compBody <- typeof(xBody)
      yield Ty.Unit / (compCond.eff ++ compBody.eff)

    case Expr.Seq(_, Array()) => ok(Ty.Unit / noEff)
    case Expr.Seq(_, Array(xLast)) => typeof(xLast)
    case Expr.Seq(pos, Array(x1, xRest*)) =>
      for
        comp1 <- typeof(x1)
        newCtx <- maybeBindInSeq(x1, comp1.ty)
        compRest <- typeof(using newCtx)(Expr.Seq(pos, xRest.toArray))
      yield compRest.ty / (compRest.eff ++ comp1.eff)

    case Expr.Unary(_, UnOp.NEGATE, x) =>
      typeof(x) assuredThat (c => c.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))

    case Expr.Unary(_, UnOp.NOT, x) =>
      typeof(x) assuredThat (c => c.ty shouldBeEquivTo Ty.Bool)

    case Expr.Binary(_, BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV, x1, x2) =>
      for
        comp1 <- typeof(x1) assuredThat (c => c.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
        comp2 <- typeof(x2) assuredThat (c => c.ty shouldBeEquivTo comp1.ty)
      yield comp1.ty / (comp1.eff ++ comp2.eff)

    case Expr.Binary(_, BinOp.LT | BinOp.LTE | BinOp.GT | BinOp.GTE, x1, x2) =>
      for
        comp1 <- typeof(x1) assuredThat (c => c.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
        comp2 <- typeof(x2) assuredThat (c => c.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
      yield Ty.Bool / (comp1.eff ++ comp2.eff)

    case Expr.Binary(_, BinOp.EQ | BinOp.NEQ, x1, x2) =>
      for
        comp1 <- typeof(x1)
        comp2 <- typeof(x2)
      yield Ty.Bool / (comp1.eff ++ comp2.eff)

    case Expr.Call(_, xCallee, xArgs) =>
      for
        compCallee <- typeof(xCallee)
        tyFn <- requireFnTy(compCallee.ty)
        compsArgs <- xArgs.mapM(typeof) assuredThat (cs => Ty.Tuple(cs.tys) shouldBeSubtypeOf Ty.Tuple(tyFn.args))
      yield tyFn.ret / (compCallee.eff ++ compsArgs.unitedEff ++ tyFn.eff)

    case Expr.VarDecl(_, name, tyExpr, x) =>
      for
        _ <- requireUnboundVal(name)
        tyDeclared <- eval(tyExpr)
        comp <- typeof(x) assuredThat (c => c.ty shouldBeSubtypeOf tyDeclared)
      yield tyDeclared / comp.eff

    case Expr.InferringVarDecl(_, name, x) =>
      typeof(x) assuredThat (_ => requireUnboundVal(name))

    case Expr.Assign(_, name, x) =>
      for
        tyDeclared <- requireBoundVal(name)
        comp <- typeof(x) assuredThat (c => c.ty shouldBeSubtypeOf tyDeclared)
      yield comp

    case Expr.Id(_, name) =>
      requireBoundVal(name).map(ty => ty / noEff)

    case Expr.Do(_, effName, opName, xArgs) =>
      for
        eff <- requireBoundEff(effName)
        op <- requireDefinedEffOp(eff, opName)
        compsArgs <- xArgs.mapM(typeof) assuredThat (cs => Ty.Tuple(cs.tys) shouldBeSubtypeOf Ty.Tuple(op.args))
      yield op.ret / (compsArgs.unitedEff ++ op.eff + EffTy(effName))



private def maybeBindInSeq(using ctx: CompoundCtx)(term: Expr, ty: Ty): Checked[CompoundCtx] =
  given Pos = term.pos
  term match
    case Expr.VarDecl(_, name, tyExpr, _) => eval(tyExpr).map(ty => ctx.bindVal(name, ty))
    case Expr.InferringVarDecl(_, name, _) => ok(ctx.bindVal(name, ty))
    case _ => ok(ctx)

private def union(ty1: Ty, rest: Ty*): Ty =
  if rest.isEmpty then ty1 else
    val u = Ty.Union(Array(ty1) ++ rest)
    if u === ty1 then ty1 else u
