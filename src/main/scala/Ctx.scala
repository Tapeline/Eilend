package dev.tapeline.eilend

import typechecker.Ty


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

class CompoundCtx(val vars: Ctx[Ty], val fns: Ctx[Ty.Fn]):
  def bindFn(name: String, fn: Ty.Fn): CompoundCtx =
    CompoundCtx(vars, fns.bind(name, fn))

  def bindVar(name: String, ty: Ty): CompoundCtx =
    CompoundCtx(vars.bind(name, ty), fns)

  def bindAllVars(a: Array[(String, Ty)]): CompoundCtx =
    CompoundCtx(vars.bindAll(a), fns)

def freshCtx: CompoundCtx = CompoundCtx(Ctx(List()), Ctx(List()))
