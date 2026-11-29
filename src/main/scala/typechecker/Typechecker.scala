package dev.tapeline.eilend
package typechecker

import scala.annotation.tailrec
import parser.{BinOp, EffDef, EffTyExpr, Expr, FnDef, ProgramDef, TyExpr, UnOp}

import scala.collection.immutable.{AbstractSeq, LinearSeq}


private def ok(c: Comp): CheckedComp = Right(c)
private def ok(t: Ty): CheckedComp = Right(Comp(t))
private def okTy(t: Ty): CheckedTy = Right(t)
def fail(pos: Pos, msg: String): CheckedComp = Left(TypeError(pos, msg))
extension (e: Positionable) def fail(msg: String): CheckedComp = Left(TypeError(e.pos, msg))
extension (e: Positionable) def failTy(msg: String): CheckedTy = Left(TypeError(e.pos, msg))
extension (comps: Array[Comp])
  def allEffects: EffRow = comps.collect(_.eff).foldLeft(EffRow())((row, x) => row ++ x)
  def onlyTys: Array[Ty] = comps.collect(_.ty)

private def unionify(tys: Array[Ty]) =
  (tys.toSet - Ty.Bottom).toArray match
    case Array() => Ty.Bottom
    case Array(single) => single
    case many => Ty.Union(many)

def typeof(term: Expr, ctx: CompoundCtx): CheckedComp =
  val typeofInThisCtx = t => typeof(t, ctx)
  term match
    case Expr.HandlerDecl(pos, effName, opHandlers) =>
      ctx.effs.tryFind(effName) match
        case Some(eff) =>
          val providedOps = opHandlers.map(_.opName).toSet
          val requiredOps = eff.ops.map(_.name).toSet
          if (providedOps -- requiredOps).nonEmpty then term.fail(s"Extra ops provided: ${providedOps -- requiredOps}")
          else opHandlers.mapO(h => eff.ops.find(_.name == h.opName).map((h, _))) match
            case None => term.fail(s"Ops not provided: ${requiredOps -- providedOps}")
            case Some(opMap) =>
              for
                checkedOps <- opMap.mapM { case (handler, op) =>
                  for
                    handlerComp <- typeof(handler.body, ctx.bindAllVars(handler.args.zip(op.args)))
                    _ <- if handlerComp.ty != op.ret then handler.fail(s"Return type should be ${op.ret}")
                      else ok(handlerComp)
                  yield (handler, op, handlerComp)
                }
              yield Comp(Ty.Handler(eff.name, unionify(checkedOps.collect(_._3.ty)), checkedOps.collect(_._3).allEffects))
        case None => term.fail(s"$effName is undefined")

    case Expr.Handle(pos, handler, comp) =>
      typeofInThisCtx(handler).flatMap {
        case h@Comp(Ty.Handler(forEff, ret, effs), _) =>
          typeofInThisCtx(comp).map(compTy =>
            if compTy.eff.effs.contains(EffTy(forEff))
            then Comp(ret, EffRow(compTy.eff.effs - EffTy(forEff) ++ effs.effs))
            else compTy
          )
        case h => handler.fail(s"$h is not a handler")
      }

    case Expr.Call(pos, fn, args) =>
      for
        fnComp <- typeofInThisCtx(fn)
        argsComps <- args.mapM(typeofInThisCtx)
        comp <- fnComp.ty match
          case Ty.Fn(declaredArgsTys, declaredRetTy, declaredEffTy) =>
            if declaredArgsTys sameElements argsComps.onlyTys then ok(Comp(declaredRetTy, argsComps.allEffects ++ declaredEffTy ++ fnComp.eff))
            else term.fail(s"${argsComps.mkString("(", ", ", ")")} is not applicable to ${declaredArgsTys.mkString("(", ",", ")")}")
          case other => term.fail(s"$fnComp is not a function")     yield comp

    case Expr.Do(pos, effName, opName, args) =>
      (for
        eff <- ctx.effs.tryFind(effName)
        op <- eff.ops.find(_.name == opName)
      yield op) match
        case Some(op) =>
          for
            argsTys <- args.mapM(typeofInThisCtx)
            comp <- if op.args sameElements argsTys.onlyTys then ok(Comp(op.ret, argsTys.allEffects ++ op.eff + EffTy(effName)))
            else term.fail(s"${argsTys.mkString("(", ", ", ")")} is not applicable to $op")
          yield comp
        case None => term.fail(s"Effect operation $effName.$opName is undefined")

    case Expr.VarDecl(pos, name, ty, init) =>
      for
        initComp <- typeofInThisCtx(init)
        iTy <- interpretTy(ty)
        comp <- if initComp.ty == iTy then ok(Comp(iTy, initComp.eff)) else init.fail(s"$initComp is not assignable to $iTy")
      yield comp
    case Expr.InferringVarDecl(pos, name, init) =>
      typeofInThisCtx(init)

    case Expr.Seq(pos, exprs) =>
      def checkInSeq(sTerms: Seq[Expr], sCtx: CompoundCtx): Checked[Array[Comp]] = sTerms match
        case Seq() => Right(Array[Comp]())
        case Seq(Expr.VarDecl(pos, name, ty, init), rest*) =>
          for
            initComp <- typeof(sTerms.head, sCtx)
            restComps <- checkInSeq(rest, sCtx.bindVar(name, initComp.ty))
          yield Array(initComp) ++ restComps
        case Seq(Expr.InferringVarDecl(pos, name, init), rest*) =>
          for
            initComp <- typeof(sTerms.head, sCtx)
            restComps <- checkInSeq(rest, sCtx.bindVar(name, initComp.ty))
          yield Array(initComp) ++ restComps
        case Seq(nonDecl, rest*) =>
          for
            initComp <- typeof(sTerms.head, sCtx)
            restComps <- checkInSeq(rest, sCtx)
          yield Array(initComp) ++ restComps
      checkInSeq(exprs, ctx).map {
        case Array() => Comp(Ty.Bottom)
        case comps => Comp(comps.last.ty, comps.allEffects)
      }

    case Expr.While(pos, cond, body) =>
      typeofInThisCtx(cond).flatMap {
        case Comp(Ty.Bool, condEff) => typeofInThisCtx(body).map(bodyComp => Comp(Ty.Bottom, bodyComp.eff ++ condEff))
        case other => cond.fail(s"Expected Bool as condition, but got $other")
      }
    case Expr.If(pos, cond, trueBranch, falseBranch) =>
      typeofInThisCtx(cond).flatMap {
        case Comp(Ty.Bool, condEff) => for
          trueComp <- typeofInThisCtx(trueBranch)
          falseComp <- typeofInThisCtx(falseBranch)
        yield
          if trueComp.ty == falseComp.ty then Comp(trueComp.ty, trueComp.eff ++ falseComp.eff)
          else Comp(unionify(Array(trueComp.ty, falseComp.ty)), trueComp.eff ++ falseComp.eff)
        case other => cond.fail(s"Expected Bool as condition, but got $other")
      }

    case Expr.Binary(pos, op, lhs, rhs) =>
      for
        lComp <- typeofInThisCtx(lhs)
        rComp <- typeofInThisCtx(rhs)
        resComp <- (lComp.ty, op, rComp.ty) match
          case (Ty.Int, BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV, Ty.Int) => ok(Ty.Int)
          case (Ty.Float | Ty.Int, BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV, Ty.Float | Ty.Int) => ok(Ty.Float)
          case (Ty.Str, BinOp.ADD, Ty.Str) => ok(Ty.Str)
          case (_, BinOp.EQ | BinOp.NEQ, _) => ok(Ty.Bool)
          case (Ty.Float | Ty.Int, BinOp.LT | BinOp.GT | BinOp.GTE | BinOp.LTE, Ty.Float | Ty.Int) => ok(Ty.Bool)
          //case (Ty.Handler(forEff1, ret1, eff1), BinOp.ADD, TyHandler(forEff2, ret2, eff2)) => ok()
          case _ => term.fail(s"Operator $op is not defined for $lComp, $rComp")
      yield Comp(resComp.ty, lComp.eff ++ rComp.eff)

    case Expr.Unary(pos, op, expr) =>
      for
        eComp <- typeofInThisCtx(expr)
        resComp <- (op, eComp.ty) match
          case (UnOp.NEGATE, Ty.Float | Ty.Int) => ok(eComp)
          case (UnOp.NOT, Ty.Bool) => ok(eComp)
          case _ => expr.fail(s"Operator $op is not defined for $eComp")
      yield resComp

    case Expr.Id(pos, id) =>
      ctx.vars.tryFind(id).orElse {ctx.fns.tryFind(id)} match
        case Some(value) => ok(value)
        case None => term.fail(s"$id is undefined")
        
    case Expr.Assign(pos, name, value) =>
      ctx.vars.tryFind(name) match
        case Some(boundTy) => typeofInThisCtx(value).flatMap(comp =>
          if comp.ty == boundTy then ok(comp) else term.fail(s"Cannot assign $comp to $boundTy"))
        case None => term.fail(s"$name is undefined")

    case Expr.Tuple(pos, items) =>
      items.mapM(typeofInThisCtx).map(comps => Comp(Ty.Tuple(comps.onlyTys), comps.allEffects))

    case Expr.IntV(pos, value) => ok(Ty.Int)
    case Expr.FloatV(pos, value) => ok(Ty.Float)
    case Expr.StrV(pos, value) => ok(Ty.Str)
    case Expr.BoolV(pos, value) => ok(Ty.Bool)
    case Expr.UnitV(pos) => ok(Ty.Unit)

def typecheckFn(fnDef: FnDef, ctx: CompoundCtx): CheckedTy =
  for 
    declaredArgs <- fnDef.args.mapM(arg => interpretTy(arg.ty).map((arg.name, _)))
    declaredRet <- interpretTy(fnDef.ret)
    declaredEff = interpretEff(fnDef.eff)
    bodyComp <- typeof(fnDef.body, ctx.bindAllVars(declaredArgs))
    ty <- 
      if bodyComp.ty == declaredRet then
        if bodyComp.eff == declaredEff then
          okTy(Ty.Fn(declaredArgs.map(_._2), declaredRet, declaredEff))
        else fnDef.failTy(s"Declared ($declaredEff) and actual (${bodyComp.eff}) effects don't match")
      else fnDef.failTy(s"Declared ($declaredRet) and actual (${bodyComp.ty}) return types don't match")
  yield ty

def interpretEff(effTyExpr: EffTyExpr): EffRow =
  effTyExpr match
    case EffTyExpr.Empty(pos) => EffRow()
    case EffTyExpr.Id(pos, id) => EffRow(Set(EffTy(id)))
    case EffTyExpr.Row(pos, effs) => EffRow(effs.map(eff => EffTy(eff.id)).toSet)
    
def interpretTy(tyExpr: TyExpr): CheckedTy =
  tyExpr match
    case TyExpr.Empty(pos) => okTy(Ty.Bottom)
    case TyExpr.Id(pos, "Unit") => okTy(Ty.Unit)
    case TyExpr.Id(pos, "Int") => okTy(Ty.Int)
    case TyExpr.Id(pos, "Bool") => okTy(Ty.Bool)
    case TyExpr.Id(pos, "Str") => okTy(Ty.Str)
    case TyExpr.Id(pos, "Float") => okTy(Ty.Float)
    case TyExpr.Id(pos, id) => tyExpr.failTy("unimplemented")
    case TyExpr.Tuple(pos, items) => items.mapM(interpretTy).map(tys => Ty.Tuple(tys))
    case TyExpr.Union(pos, tys) => tys.mapM(interpretTy).map(tys => Ty.Tuple(tys))
    case TyExpr.Fn(pos, args, ret, eff) => tyExpr.failTy("unimplemented")

def typecheckProgram(program: ProgramDef): Checked[CompoundCtx] =
  for
    ctx <- constructInitialCtx(program)
    _ <- program.fnDefs.mapM(fn => typecheckFn(fn, ctx))
  yield ctx

def constructInitialCtx(program: ProgramDef): Checked[CompoundCtx] =
  def constructEffs(defs: Seq[EffDef], ctx: CompoundCtx): Checked[CompoundCtx] = defs match
    case Seq() => Right(ctx)
    case Seq(eff, rest*) =>
      for
        ops <- eff.ops.mapM(op =>
          for
            iArgs <- op.args.mapM(arg => interpretTy(arg.ty))
            iRet <- interpretTy(op.ret)
            iEff = interpretEff(op.eff)
          yield EffOp(op.name, iArgs, iRet, iEff))
        newCtx = ctx.bindEff(eff.name, ops)
        restCtx <- constructEffs(rest, newCtx)
      yield restCtx

  def constructFns(defs: Seq[FnDef], ctx: CompoundCtx): Checked[CompoundCtx] = defs match
    case Seq() => Right(ctx)
    case Seq(fn, rest*) =>
      for
        iRet <- interpretTy(fn.ret)
        iArgs <- fn.args.mapM(a => interpretTy(a.ty))
        iEff = interpretEff(fn.eff)
        newCtx = ctx.bindFn(fn.name, Ty.Fn(iArgs, iRet, iEff))
        restCtx <- constructFns(rest, newCtx)
      yield restCtx

  for
    withEffs <- constructEffs(program.effDefs, freshCtx)
    withFns <- constructFns(program.fnDefs, withEffs)
  yield withFns
