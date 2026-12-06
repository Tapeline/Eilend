package dev.tapeline.eilend
package typechecker

import scala.annotation.tailrec
import parser.{BinOp, EffDef, EffTyExpr, Expr, FnDef, ProgramDef, TyExpr, UnOp}

import scala.collection.immutable.{AbstractSeq, LinearSeq}

def typecheckProgram(program: ProgramDef): Checked[CompoundCtx] =
  for
    ctx <- constructInitialCtx(program)
    given CompoundCtx = ctx
    _ <- program.fnDefs.mapM(typecheckFn)
  yield ctx

private def typecheckFn(using ctx: CompoundCtx)(fnDef: FnDef): Checked[Ty] =
  given Pos = fnDef.pos
  for
    declaredArgs <- fnDef.args.mapM(arg => eval(arg.ty).map((arg.name, _)))
    declaredRet <- eval(fnDef.ret)
    declaredEff = eval(fnDef.eff)
    bodyComp <- typeof(using ctx.bindAllVals(declaredArgs))(fnDef.body)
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
