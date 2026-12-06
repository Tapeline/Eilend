package dev.tapeline.eilend
package typechecker

import parser.Expr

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
      typeof(xCond)
