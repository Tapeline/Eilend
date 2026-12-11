package dev.tapeline.eilend
package compiler

import parser.Expr
import compiler.Compiler.*

def compileTerm(using vs: VisitorState, es: EmitterState)(expr: Expr): Compiler[Unit] =
  given VisitorState = vs.at(expr.pos)
  expr match
    case Expr.UnitV(_) => emit(VmOp.PushUnit())
    case Expr.BoolV(_, value) => emit(VmOp.PushBool(value))
    case Expr.IntV(_, value) => emit(VmOp.PushInt(value))
    case Expr.FloatV(_, value) => emit(VmOp.PushFloat(value))
    case Expr.StrV(_, value) => intern(value).map(cpRef => emit(VmOp.PushStr(cpRef)))

    case Expr.Id(_, id) => summonVar(id).map(varRef => emit(VmOp.Load(varRef)))

    case Expr.Unary(_, op, expr) =>
      compileTerm(expr)
        .flatMap(_ => emit(mapOp(op)))
    case Expr.Binary(_, op, lhs, rhs) =>
      compileTerm(lhs)
        .flatMap(_ => compileTerm(rhs))
        .flatMap(_ => emit(mapOp(op)))
