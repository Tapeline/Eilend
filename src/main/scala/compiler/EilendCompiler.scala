package dev.tapeline.eilend
package compiler

import compiler.Compiler.*
import typechecker.{TypedExpr, TypedFnDef, TypedProgramDef}

def compileProgram(prog: TypedProgramDef): Compiled[VmProgram] = {
  var cp: Vector[VmConst] = Vector()
  prog.fnDefs.mapM(fnDef =>
    val (cp1, res) = compileFn(using cp)(fnDef)
    cp = cp1
    res
  ).map(compiled => VmProgram(compiled, cp))
}

def compileFn(using cp: Vector[VmConst])(fn: TypedFnDef): (Vector[VmConst], Compiled[VmFn]) =
  val vs = VisitorState(fn.pos)
  val (es, thisCpRef) = EmitterState(Vector(), cp).addConst(fn.name)
  given VisitorState = vs
  given EmitterState = es
  val ((vs1, es1), res) = compileTerm(fn.body)
  res match
    case Left(err) => (cp, Left(err))
    case Right(value) => (es1.cp, Right(VmFn(thisCpRef, es1.bytecode)))

def compileTerm(using vs: VisitorState, es: EmitterState)(expr: TypedExpr): Compiler[Unit] =
  given VisitorState = vs.at(expr.pos)
  expr match
    case TypedExpr.UnitV(_, _) => emit(VmOp.PushUnit())
    case TypedExpr.BoolV(_, _, value) => emit(VmOp.PushBool(value))
    case TypedExpr.IntV(_, _, value) => emit(VmOp.PushInt(value))
    case TypedExpr.FloatV(_, _, value) => emit(VmOp.PushFloat(value))
    case TypedExpr.StrV(_, _, value) => intern(value).flatMap(cpRef => emit(VmOp.PushStr(cpRef)))

    case TypedExpr.Id(_, _, id) => summonVar(id).flatMap(varRef => emit(VmOp.Load(varRef)))

    case TypedExpr.Unary(_, _, op, expr) =>
      compileTerm(expr)
        .flatMap(_ => emit(mapOp(op)))

    case TypedExpr.Binary(_, _, op, lhs, rhs) =>
      compileTerm(lhs)
        .flatMap(_ => compileTerm(rhs))
        .flatMap(_ => emit(mapOp(op)))
