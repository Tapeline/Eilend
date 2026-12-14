package dev.tapeline.eilend
package typechecker

import parser.{BinOp, Expr, OpHandlerDecl, UnOp}

def typeof(using ctx: CompoundCtx)(term: Expr): Checked[TypedExpr] =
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
      yield union(comp1.ty, comp2.ty) / (comp1.eff ++ comp2.eff ++ compCond.eff)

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
      typeof(x) assuredThat (c => c.ty shouldBeSubtypeOf Ty.Bool)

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

    case Expr.Handle(_, xHandler, xEffectful) =>
      for
        compHandler <- typeof(xHandler)
        tyHandler <- requireHandlerTy(compHandler.ty)
        compEffectful <- typeof(xEffectful)
        consumedEffectful = compEffectful.eff - EffTy(tyHandler.forEff)
        _ <- compEffectful.ty shouldBeSubtypeOf tyHandler.inTy
        _ <- consumedEffectful shouldBeSubsetOf tyHandler.inEff
      yield tyHandler.outTy / (consumedEffectful ++ compHandler.eff ++ tyHandler.outEff)

    case Expr.HandlerDecl(_, effName, inTyExpr, inEffExpr, opHandlers, retHandler) =>
      val inEff = eval(inEffExpr)
      for
        targetEff <- requireBoundEff(effName)
        inTy <- eval(inTyExpr)
        opMappings <- ensureMatchingOps(targetEff, opHandlers)
        retComp <- typeof(using ctx.bindVal(retHandler.arg, inTy))(retHandler.body)
        finComp <- tryResolveHandlerOut(opMappings, retComp, inEff, retComp.ty, retComp.eff, opHandlers.length + 1)
      yield Ty.Handler(effName, inTy, inEff, finComp.ty, finComp.eff) / noEff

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

private def ensureMatchingOps(using pos: Pos)(eff: Eff, handlers: Array[OpHandlerDecl]): Checked[Array[(EffOp, OpHandlerDecl)]] =
  eff.ops.mapO(needed => handlers.find(_.opName == needed.name).map((needed, _))) match
    case None =>
      fail(s"not all needed ops are present: ${eff.ops.map(_.name).toSet - handlers.map(_.opName).toSet} are missing")
    case Some(mapping) =>
      mapping.mapM((decl, prov) =>
        if decl.args.length != prov.args.length then fail(s"$decl arity does not match $prov") else ok((decl, prov)))

private def tryResolveHandlerOut(using ctx: CompoundCtx, pos: Pos)(
  opHandlers: Array[(EffOp, OpHandlerDecl)],
  retComp: Comp,
  inEff: EffRow,
  curOutTy: Ty,
  curOutEff: EffRow,
  tyStepsLeft: Int
): Checked[Comp] =
  for
    opComps <- opHandlers.mapM((op, h) =>
      typeof(
        using ctx.bindAllVals(h.args zip op.args)
        .bindVal("resume", Ty.Fn(Array(op.ret), curOutTy, inEff ++ curOutEff))
      )(h.body))
    nextOutTy = union(retComp.ty, opComps.tys*)
    nextOutEff = retComp.eff ++ opComps.unitedEff
    res <-
      if nextOutTy <= curOutTy && nextOutEff <= curOutEff then
        ok(curOutTy / curOutEff)
      else if !(nextOutTy <= curOutTy) && tyStepsLeft <= 0 then
        fail("cannot infer recursive handler return type")
      else
        tryResolveHandlerOut(
          opHandlers, retComp, inEff, nextOutTy, nextOutEff,
          if nextOutTy <= curOutTy then tyStepsLeft else tyStepsLeft - 1  // some limits so we don't slam into SO
        )
  yield res
