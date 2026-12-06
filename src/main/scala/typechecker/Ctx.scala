package dev.tapeline.eilend
package typechecker

import typechecker.{Eff, EffOp, Ty}


class Ctx[T](val items: List[(String, T)]):
  def tryFind(key: String): Option[T] =
    items.find(_._1 == key).map(_._2)
  
  def bind(name: String, v: T): Ctx[T] =
    Ctx((name, v) :: items)
    
  def bindAll(a: Array[(String, T)]): Ctx[T] =
    a match
      case Array() => this
      case _ => bind(a(0)._1, a(0)._2).bindAll(a.slice(1, a.length + 1))
    
  def has(key: String): Boolean =
    items.find(_._1 == key) match
      case Some(_) => true
      case None => false

  override def toString: String =
    items.map(pair => s"${pair._1}=${pair._2}").mkString("{", ",", "}")

class CompoundCtx(val vals: Ctx[Ty], val tys: Ctx[Ty], val effs: Ctx[Eff]):
  def bindVal(name: String, typ: Ty): CompoundCtx =
    CompoundCtx(vals.bind(name, typ), tys, effs)

  def bindAllVals(pairs: Array[(String, Ty)]): CompoundCtx =
    CompoundCtx(vals.bindAll(pairs), tys, effs)

  def bindTy(name: String, repr: Ty): CompoundCtx =
    CompoundCtx(vals, tys.bind(name, repr), effs)

  def bindEff(name: String, ops: Array[EffOp]): CompoundCtx =
    CompoundCtx(vals, tys, effs.bind(name, Eff(name, ops)))

  override def toString: String =
    s"Γ=$vals;Δ=$tys;Σ=$effs"

def freshCtx: CompoundCtx = CompoundCtx(Ctx(List()), Ctx(List()), Ctx(List()))
