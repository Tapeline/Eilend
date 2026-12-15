package dev.tapeline.eilend
package typechecker

import parser.{BinOp, Expr, OpHandlerDecl, UnOp}

def typeof(using ctx: CompoundCtx)(term: Expr): Checked[TypedExpr] =
  given Pos = term.pos
  term match
    case t @ Expr.IntV(_, _) => ok(t ::: (Ty.Int / noEff))
    case t @ Expr.FloatV(_, _) => ok(t ::: (Ty.Float / noEff))
    case t @ Expr.StrV(_, _) => ok(t ::: (Ty.Str / noEff))
    case t @ Expr.BoolV(_, _) => ok(t ::: (Ty.Bool / noEff))
    case t @ Expr.UnitV(_) => ok(t ::: (Ty.Unit / noEff))

    case t @ Expr.Tuple(_, xs) =>
      xs.mapM(typeof).map(items =>
        t ::: (Ty.Tuple(items.map(_.real.ty)) / unitedEff(items), items)
      )

    case t @ Expr.If(_, xCond, x1, x2) =>
      for
        cond <- typeof(xCond) assuredThat (_.real.ty shouldBeSubtypeOf Ty.Bool)
        trueBranch <- typeof(x1)
        falseBranch <- typeof(x2)
      yield
        t ::: (
          union(trueBranch.real.ty, falseBranch.real.ty) / (trueBranch.real.eff ++ falseBranch.real.eff ++ cond.real.eff),
          cond, trueBranch, falseBranch
        )

    case t @ Expr.While(_, xCond, xBody) =>
      for
        cond <- typeof(xCond) assuredThat (_.real.ty shouldBeSubtypeOf Ty.Bool)
        body <- typeof(xBody)
      yield t ::: (Ty.Unit / (cond.real.eff ++ body.real.eff), cond, body)

    case t @ Expr.Seq(_, Array()) => ok(t ::: (Ty.Unit / noEff, Array.empty[TypedExpr]))
    case t @ Expr.Seq(_, Array(xLast)) => typeof(xLast).map(last => t ::: (last.real, Array(last)))
    case t @ Expr.Seq(pos, Array(x1, xRest*)) =>
      for
        first <- typeof(x1)
        newCtx <- maybeBindInSeq(x1, first.real.ty)
        rest <- typeof(using newCtx)(Expr.Seq(pos, xRest.toArray))
      yield
        val restItems = rest match
          case TypedExpr.Seq(_, _, items) => items
          case _ => Array(rest)
        t ::: (
          rest.real.ty / (first.real.eff ++ rest.real.eff),
          Array(first) ++ restItems
        )

    case t @ Expr.Unary(_, UnOp.NEGATE, x) =>
      typeof(x)
        .assuredThat(_.real.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
        .map(c => t ::: (c.real, UnOp.NEGATE, c))

    case t @ Expr.Unary(_, UnOp.NOT, x) =>
      typeof(x)
        .assuredThat(_.real.ty shouldBeSubtypeOf Ty.Bool)
        .map(c => t ::: (c.real, UnOp.NOT, c))

    case t @ Expr.Binary(_, op @ (BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV), x1, x2) =>
      for
        lhs <- typeof(x1) assuredThat (_.real.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
        rhs <- typeof(x2) assuredThat (_.real.ty shouldBeEquivTo lhs.real.ty)
      yield t ::: (lhs.real.ty / (lhs.real.eff ++ rhs.real.eff), op, lhs, rhs)

    case t @ Expr.Binary(_, op @ (BinOp.LT | BinOp.LTE | BinOp.GT | BinOp.GTE), x1, x2) =>
      for
        lhs <- typeof(x1) assuredThat (_.real.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
        rhs <- typeof(x2) assuredThat (_.real.ty shouldBeSubtypeOf union(Ty.Int, Ty.Float))
      yield t ::: (Ty.Bool / (lhs.real.eff ++ rhs.real.eff), op, lhs, rhs)

    case t @ Expr.Binary(_, op @ (BinOp.EQ | BinOp.NEQ), x1, x2) =>
      for
        lhs <- typeof(x1)
        rhs <- typeof(x2)
      yield t ::: (Ty.Bool / (lhs.real.eff ++ rhs.real.eff), op, lhs, rhs)

    case t @ Expr.Call(_, xCallee, xArgs) =>
      for
        callee <- typeof(xCallee)
        fn <- requireFnTy(callee.real.ty)
        args <- xArgs.mapM(typeof).assuredThat(xs => Ty.Tuple(xs.map(_.real.ty)) shouldBeSubtypeOf Ty.Tuple(fn.args))
      yield
        t ::: (fn.ret / (callee.real.eff ++ unitedEff(args) ++ fn.eff), callee, args)

    case t @ Expr.VarDecl(_, name, tyExpr, x) =>
      for
        _ <- requireUnboundVal(name)
        declaredTy <- eval(tyExpr)
        value <- typeof(x).assuredThat(c => c.real.ty shouldBeSubtypeOf declaredTy.real)
      yield t ::: (declaredTy.real / value.real.eff, name, declaredTy, value)

    case t @ Expr.InferringVarDecl(_, name, x) =>
      typeof(x)
        .assuredThat(_ => requireUnboundVal(name))
        .map(value => t ::: (value.real, name, value))

    case t @ Expr.Assign(_, name, x) =>
      for
        declaredTy <- requireBoundVal(name)
        value <- typeof(x) assuredThat (_.real.ty shouldBeSubtypeOf declaredTy)
      yield t ::: (value.real, name, value)

    case t @ Expr.Id(_, name) =>
      requireBoundVal(name).map(ty => t ::: (ty / noEff))

    case t @ Expr.Do(_, effName, opName, xArgs) =>
      for
        eff <- requireBoundEff(effName)
        op <- requireDefinedEffOp(eff, opName)
        args <- xArgs.mapM(typeof).assuredThat(xs => Ty.Tuple(xs.map(_.real.ty)) shouldBeSubtypeOf Ty.Tuple(op.args))
      yield
        t ::: (
          op.ret / (unitedEff(args) ++ op.eff + EffTy(effName)),
          effName, opName, args
        )

    case t @ Expr.Handle(_, xHandler, xEffectful) =>
      for
        handler <- typeof(xHandler)
        handlerTy <- requireHandlerTy(handler.real.ty)
        effectful <- typeof(xEffectful)
        consumedEffects = effectful.real.eff - EffTy(handlerTy.forEff)
        _ <- effectful.real.ty shouldBeSubtypeOf handlerTy.inTy
        _ <- consumedEffects shouldBeSubsetOf handlerTy.inEff
      yield
        t ::: (
          handlerTy.outTy / (consumedEffects ++ handler.real.eff ++ handlerTy.outEff),
          handler, effectful
        )

    case t @ Expr.HandlerDecl(_, effName, inTyExpr, inEffExpr, opHandlers, retHandler) =>
      val inEff = eval(inEffExpr)
      for
        targetEff <- requireBoundEff(effName)
        inTy <- eval(inTyExpr)
        mappings <- ensureMatchingOps(targetEff, opHandlers)
        retBody <- typeof(using ctx.bindVal(retHandler.arg, inTy.real))(retHandler.body)
        resolved <- tryResolveHandlerOut(
          mappings, retBody, inEff.real, retBody.real.ty,
          retBody.real.eff, opHandlers.length + 1
        )
      yield
        t ::: (
          Ty.Handler(effName, inTy.real, inEff.real, resolved.out.ty, resolved.out.eff) / noEff,
          effName, inTy, inEff, resolved.opHandlers, 
          TypedRetHandlerDecl(retHandler.pos, retHandler.arg, retBody)
        )

private def maybeBindInSeq(using ctx: CompoundCtx)(term: Expr, ty: Ty): Checked[CompoundCtx] =
  given Pos = term.pos
  term match
    case Expr.VarDecl(_, name, tyExpr, _) => eval(tyExpr).map(t => ctx.bindVal(name, t.real))
    case Expr.InferringVarDecl(_, name, _) => ok(ctx.bindVal(name, ty))
    case _ => ok(ctx)

private def union(ty1: Ty, rest: Ty*): Ty =
  if rest.isEmpty then ty1 else
    val u = Ty.Union(Array(ty1) ++ rest)
    if u === ty1 then ty1 else u

private def ensureMatchingOps(using pos: Pos)(
  eff: Eff,
  handlers: Array[OpHandlerDecl]
): Checked[Array[(EffOp, OpHandlerDecl)]] =
  eff.ops.mapO(needed => handlers.find(_.opName == needed.name).map((needed, _))) match
    case None => 
      fail(s"not all needed ops are present: ${eff.ops.map(_.name).toSet -- handlers.map(_.opName).toSet} are missing")
    case Some(mapping) =>
      mapping.mapM((decl, provided) =>
        if decl.args.length != provided.args.length then fail(s"$decl arity does not match $provided")
        else ok((decl, provided))
      )

private final case class ResolvedHandler(
  out: Comp,
  opHandlers: Array[TypedOpHandlerDecl]
)

private def tryResolveHandlerOut(using ctx: CompoundCtx, pos: Pos)(
  opHandlers: Array[(EffOp, OpHandlerDecl)],
  retBody: TypedExpr,
  inEff: EffRow,
  curOutTy: Ty,
  curOutEff: EffRow,
  tyStepsLeft: Int
): Checked[ResolvedHandler] =
  for
    typedOps <- opHandlers.mapM { (op, handler) =>
      val handlerCtx =
        ctx.bindAllVals(handler.args.zip(op.args))
          .bindVal(
            "resume",
            Ty.Fn(Array(op.ret), curOutTy, inEff ++ curOutEff)
          )

      typeof(using handlerCtx)(handler.body).map { body =>
        (op, TypedOpHandlerDecl(handler.pos, handler.opName, handler.args, body))
      }
    }

    nextOutTy = union(retBody.real.ty, typedOps.map(_._2.body.real.ty)*)
    nextOutEff =
      retBody.real.eff ++
        typedOps.map(_._2.body.real.eff).foldLeft(EffRow())(_ ++ _)

    resolved <-
      if nextOutTy <= curOutTy && nextOutEff <= curOutEff then
        ok(ResolvedHandler(curOutTy / curOutEff, typedOps.map(_._2)))
      else if !(nextOutTy <= curOutTy) && tyStepsLeft <= 0 then
        fail("cannot infer recursive handler return type")
      else
        tryResolveHandlerOut(
          opHandlers,
          retBody,
          inEff,
          nextOutTy,
          nextOutEff,
          if nextOutTy <= curOutTy then tyStepsLeft else tyStepsLeft - 1
        )
  yield resolved
