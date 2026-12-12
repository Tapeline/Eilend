package dev.tapeline.eilend
package typechecker

import parser.{EffDef, ProgramDef, FnDef, Expr, TyExpr, TyDef, OpDef}

import scala.annotation.tailrec
import scala.collection.immutable.{AbstractSeq, LinearSeq}

def enrichTypes(program: ProgramDef): Checked[TypedProgramDef] =
  for
    ctx <- constructInitialCtx(program)
    given CompoundCtx = ctx
    typedTys <- enrichTyDefs(program.tyDefs)
    typedEffs <- program.effDefs.mapM(enrichEffDef)
    typedFns <- program.fnDefs.mapM(enrichFnDef)
  yield TypedProgramDef(typedTys, typedEffs, typedFns)

private def enrichTyDefs(using ctx: CompoundCtx)(tyDefs: Seq[TyDef]): Checked[Array[TypedTyDef]] =
  tyDefs match
    case Seq() => ok(Array[TypedTyDef]())
    case Seq(last) => enrichTyDef(last).map(typedLast => Array(typedLast))
    case Seq(head, tail*) =>
      for
        typedHead <- enrichTyDef(head)
        typedTail <- enrichTyDefs(using ctx.bindTy(head.name, typedHead.ty.real))(tail)
      yield Array(typedHead) ++ typedTail

private def enrichTyDef(using ctx: CompoundCtx)(tyDef: TyDef): Checked[TypedTyDef] =
  given Pos = tyDef.pos
  evalAndPreserve(tyDef.ty).map(realTy => TypedTyDef(tyDef.pos, tyDef.name, realTy))

private def enrichEffDef(using ctx: CompoundCtx)(effDef: EffDef): Checked[TypedEffDef] =
  effDef.ops.mapM(enrichOpDef).map(realOps => TypedEffDef(effDef.pos, effDef.name, realOps))

private def enrichOpDef(using ctx: CompoundCtx)(opDef: OpDef): Checked[TypedOpDef] =
  for
    typedArgs <- opDef.args.mapM(
      arg => evalAndPreserve(arg.ty).map(
        realArgTy => TypedArgDef(arg.pos, arg.name, realArgTy)))
    typedRet <- evalAndPreserve(opDef.ret)
    typedEff = evalAndPreserve(opDef.eff)
  yield TypedOpDef(opDef.pos, opDef.name, typedArgs, typedRet, typedEff)

private def enrichFnDef(using ctx: CompoundCtx)(fnDef: FnDef): Checked[TypedFnDef] =
  given Pos = fnDef.pos
  for
    typedArgs <- fnDef.args.mapM(
      arg => evalAndPreserve(arg.ty).map(
        realArgTy => TypedArgDef(arg.pos, arg.name, realArgTy)))
    typedRet <- evalAndPreserve(fnDef.ret)
    typedEff = evalAndPreserve(fnDef.eff)
    typedBody <- enrichExpr(using ctx.bindAllVals(declaredArgs))(fnDef.body)
    _ <- bodyComp.ty shouldBeSubtypeOf declaredRet
    _ <- bodyComp.eff shouldBeSubsetOf declaredEff
  yield Ty.Fn(declaredArgs.map(_._2), declaredRet, declaredEff)

private def constructInitialCtx(program: ProgramDef): Checked[CompoundCtx] =
  def constructEffs(using ctx: CompoundCtx)(defs: Seq[EffDef]): Checked[CompoundCtx] = defs match
    case Seq() => Right(ctx)
    case Seq(eff, rest*) =>
      for
        ops <- eff.ops.mapM(op =>
          for
            iArgs <- op.args.mapM(arg => eval(arg.ty))
            iRet <- eval(op.ret)
            iEff = eval(op.eff)
          yield EffOp(op.name, iArgs, iRet, iEff))
        restCtx <- constructEffs(using ctx.bindEff(eff.name, ops))(rest)
      yield restCtx

  def constructFns(using ctx: CompoundCtx)(defs: Seq[FnDef]): Checked[CompoundCtx] = defs match
    case Seq() => Right(ctx)
    case Seq(fn, rest*) =>
      for
        iRet <- eval(fn.ret)
        iArgs <- fn.args.mapM(a => eval(a.ty))
        iEff = eval(fn.eff)
        restCtx <- constructFns(using ctx.bindVal(fn.name, Ty.Fn(iArgs, iRet, iEff)))(rest)
      yield restCtx

  for
    withEffs <- constructEffs(using freshCtx)(program.effDefs)
    withFns <- constructFns(using withEffs)(program.fnDefs)
  yield withFns
