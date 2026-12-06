package dev.tapeline.eilend
package typechecker

extension (s: Ty) def <= (t: Ty): Boolean =
  (s, t) match
    case (Ty.Bottom, _) => true
    case (Ty.Tuple(sItems), Ty.Tuple(tItems)) =>
      sItems <= tItems
    case (Ty.Fn(sArgs, sRet, sEff), Ty.Fn(tArgs, tRet, tEff)) =>
      tArgs <= sArgs && sEff <= tEff && sRet <= tRet
    case (Ty.Handler(sEff, sInTy, sInEff, sOutTy, sOutEff), Ty.Handler(tEff, tInTy, tInEff, tOutTy, tOutEff)) =>
      sEff == tEff &&
        tInTy <= sInTy &&
        tInEff <= sInEff &&
        sOutTy <= tOutTy &&
        sOutEff <= tOutEff
    case (Ty.Union(items), _) =>
      items.forall(s_i => s_i <= t)
    case (_, Ty.Union(items)) =>
      items.exists(t_i => s <= t_i)
    case _ => s === t

extension (e1: EffRow) def <= (e2: EffRow): Boolean =
  e1.effs.forall(e1_i => e2.effs.contains(e1_i))

extension (s: Array[Ty]) def <= (t: Array[Ty]): Boolean =
  s.length == t.length && (s zip t).forall((s_i, t_i) => s_i <= t_i)
