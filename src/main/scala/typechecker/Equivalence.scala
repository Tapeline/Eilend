package dev.tapeline.eilend
package typechecker

extension (a: Ty) def ===(b: Ty): Boolean =
  (a, b) match
    case (Ty.Union(as), Ty.Union(bs)) => as sameElements bs
    case (Ty.Tuple(as), Ty.Tuple(bs)) => as sameElements bs
    case _ => a == b
