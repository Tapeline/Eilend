package dev.tapeline.eilend
package typechecker

import parser.{BinOp, Expr, FnDef, ProgramDef, TyExpr, UnOp}


private def ok(t: Ty): CheckedTy = Right(t)
def fail(pos: Pos, msg: String): CheckedTy = Left(TypeError(pos, msg))
extension (e: Positionable) def fail(msg: String): CheckedTy = Left(TypeError(e.pos, msg))


def typeof(term: Expr, ctx: CompoundCtx): CheckedTy =
  val typeofInThisCtx = t => typeof(t, ctx)
  term match
    case Expr.Do(pos, effName, opName, args) => term.fail("Unimplemented")
    case Expr.VarDecl(_, _, _, _) => term.fail("Unexpected term")

    case Expr.Call(pos, fn, args) =>
      for
        fnTy <- typeofInThisCtx(fn)
        argsTys <- args.mapM(typeofInThisCtx)
        ty <- fnTy match
          case Ty.Fn(declaredArgsTys, declaredRetTy, delcaredEffTy) =>
            if declaredArgsTys sameElements argsTys then ok(declaredRetTy)
            else term.fail(s"${argsTys.mkString("(", ", ", ")")} is not applicable to $fnTy")
          case other => term.fail(s"$fnTy is not a function")
      yield ty

    case Expr.Seq(pos, exprs) =>
      var newCtx = ctx
      var err: TypeError = null
      var retTy: Ty = null
      var i = 0
      while i < exprs.length do
        if err == null then
          exprs(i) match
            case Expr.VarDecl(_, name, ty, init) =>
              (for
                iTy <- interpretTy(ty)
                initTy <- typeof(init, newCtx)
                _ <- if initTy == iTy then ok(iTy) else init.fail(s"$initTy is not assignable to $iTy")
              yield iTy) match
                case Left(value: TypeError) => err = value
                case Right(value) => newCtx = newCtx.bindVar(name, value)
            case other =>
              typeof(other, newCtx) match
                case Left(value) => err = value
                case Right(value) => retTy = value
        i = i + 1
      if err == null then ok(if i == 0 then Ty.Bottom else retTy)
      else Left(err)

    case Expr.While(pos, cond, body) =>
      typeofInThisCtx(cond).flatMap {
        case Ty.Bool => typeofInThisCtx(body).map(_ => Ty.Bottom)
        case other => cond.fail(s"Expected Bool as condition, but got $other")
      }
    case Expr.If(pos, cond, trueBranch, falseBranch) =>
      typeofInThisCtx(cond).flatMap {
        case Ty.Bool => for
          trueTy <- typeofInThisCtx(trueBranch)
          falseTy <- typeofInThisCtx(falseBranch)
        yield
          if trueTy == falseTy then trueTy
          else Ty.Union(Array(trueTy, falseTy))
        case other => cond.fail(s"Expected Bool as condition, but got $other")
      }

    case Expr.Binary(pos, op, lhs, rhs) =>
      for
        lTy <- typeofInThisCtx(lhs)
        rTy <- typeofInThisCtx(rhs)
        ty <- (lTy, op, rTy) match
          case (Ty.Int, BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV, Ty.Int) => ok(Ty.Int)
          case (Ty.Float | Ty.Int, BinOp.ADD | BinOp.SUB | BinOp.MUL | BinOp.DIV, Ty.Float | Ty.Int) => ok(Ty.Float)
          case (Ty.Str, BinOp.ADD, Ty.Str) => ok(Ty.Str)
          case (_, BinOp.EQ | BinOp.NEQ, _) => ok(Ty.Bool)
          case (Ty.Float | Ty.Int, BinOp.LT | BinOp.GT | BinOp.GTE | BinOp.LTE, Ty.Float | Ty.Int) => ok(Ty.Bool)
          case _ => term.fail(s"Operator $op is not defined for $lTy, $rTy")
      yield ty
    case Expr.Unary(pos, op, expr) =>
      for
        eTy <- typeofInThisCtx(expr)
        ty <- (op, eTy) match
          case (UnOp.NEGATE, Ty.Float | Ty.Int) => ok(eTy)
          case (UnOp.NOT, Ty.Bool) => ok(Ty.Bool)
          case _ => expr.fail(s"Operator $op is not defined for $eTy")
      yield ty

    case Expr.Id(pos, id) =>
      ctx.vars.tryFind(id).orElse {ctx.fns.tryFind(id)} match
        case Some(value) => ok(value)
        case None => term.fail(s"$id is undefined")
        
    case Expr.Assign(pos, name, value) =>
      ctx.vars.tryFind(name) match
        case Some(boundTy) => typeofInThisCtx(value).flatMap(ty =>
          if ty == boundTy then ok(ty) else term.fail(s"Cannot assign $ty to $boundTy"))
        case None => term.fail(s"$name is undefined")

    case Expr.Tuple(pos, items) => items.mapM(typeofInThisCtx).map(tys => Ty.Tuple(tys))
    case Expr.IntV(pos, value) => ok(Ty.Int)
    case Expr.FloatV(pos, value) => ok(Ty.Float)
    case Expr.StrV(pos, value) => ok(Ty.Str)
    case Expr.BoolV(pos, value) => ok(Ty.Bool)

def typecheckFn(fnDef: FnDef, ctx: CompoundCtx): CheckedTy =
  for 
    declaredArgs <- fnDef.args.mapM(arg => interpretTy(arg.ty).map((arg.name, _)))
    declaredRet <- interpretTy(fnDef.ret)
    declaredEff = EffRow(Array())
    bodyTy <- typeof(fnDef.body, ctx.bindAllVars(declaredArgs))
    ty <- 
      if bodyTy == declaredRet then ok(Ty.Fn(declaredArgs.map(_._2), declaredRet, declaredEff))
      else fnDef.fail("Declared and actual types don't match")
  yield ty
    
def interpretTy(tyExpr: TyExpr): CheckedTy =
  tyExpr match
    case TyExpr.Empty(pos) => ok(Ty.Bottom)
    case TyExpr.Id(pos, "Int") => ok(Ty.Int)
    case TyExpr.Id(pos, "Bool") => ok(Ty.Bool)
    case TyExpr.Id(pos, "Str") => ok(Ty.Str)
    case TyExpr.Id(pos, "Float") => ok(Ty.Float)
    case TyExpr.Id(pos, id) => tyExpr.fail("unimplemented")
    case TyExpr.Tuple(pos, items) => items.mapM(interpretTy).map(tys => Ty.Tuple(tys))
    case TyExpr.Union(pos, tys) => tys.mapM(interpretTy).map(tys => Ty.Tuple(tys))
    case TyExpr.Fn(pos, args, ret, eff) => tyExpr.fail("unimplemented")

def typecheckProgram(program: ProgramDef): Checked[CompoundCtx] =
  for
    ctx <- constructInitialCtx(program)
    _ <- program.fnDefs.mapM(fn => typecheckFn(fn, ctx))
  yield ctx

def constructInitialCtx(program: ProgramDef): Checked[CompoundCtx] =
  var ctx = freshCtx
  var err: TypeError = null
  program.fnDefs.foreach(fn => if err == null then
    (for
      iRet <- interpretTy(fn.ret)
      iArgs <- fn.args.mapM(a => interpretTy(a.ty))
    yield (fn.name, iArgs, iRet)) match
      case Left(value) => err = value
      case Right((name, args, ret)) => ctx = ctx.bindFn(name, Ty.Fn(args, ret, EffRow(Array())))
  )
  if err == null then Right(ctx) else Left(err)
