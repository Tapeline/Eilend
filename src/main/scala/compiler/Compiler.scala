package dev.tapeline.eilend
package compiler

import parser.{BinOp, Expr, UnOp}

final case class VisitorState(
  pos: Pos,
  vars: Map[String, VarRef] = Map.empty,
):
  def at(pos: Pos): VisitorState = VisitorState(pos, vars)
  def seekVar(name: String): Option[VarRef] = vars.get(name)
  def addVar(name: String): (VisitorState, VarRef) =
    (VisitorState(pos, vars + (name -> vars.size)), vars.size)

final case class EmitterState(
  bytecode: Vector[VmOp] = Vector(),
  cp: Vector[VmConst] = Vector(),
):
  def addOps(ops: VmOp*): EmitterState = EmitterState(bytecode ++ ops, cp)
  def seekConst(const: VmConst): Option[CpRef] = cp.indexOf(const) match
    case -1 => None
    case id => Some(id)
  def addConst(const: VmConst): (EmitterState, CpRef) =
    (EmitterState(bytecode, cp ++ Array(const)), cp.length)

type Compiler[+T] = (VisitorState, EmitterState) ?=> ((VisitorState, EmitterState), Compiled[T])

object Compiler:
  def pure[A](using vs: VisitorState, es: EmitterState)(a: A): Compiler[A] =
    ((vs, es), Right(a))

  def fail(using vs: VisitorState, es: EmitterState)(msg: String): Compiler[Nothing] =
    ((vs, es), Left(CompileError(vs.pos, msg)))

  def emit(using vs: VisitorState, es: EmitterState)(ops: VmOp*): Compiler[Unit] =
    ((vs, es.addOps(ops*)), Right(()))

  def intern(using vs: VisitorState, es: EmitterState)(const: VmConst): Compiler[CpRef] =
    es.seekConst(const) match
      case Some(cpRef) => ((vs, es), Right(cpRef))
      case None =>
        val (es1, cpRef) = es.addConst(const)
        ((vs, es1), Right(cpRef))

  def summonVar(using vs: VisitorState, es: EmitterState)(name: String): Compiler[VarRef] =
    vs.seekVar(name) match
      case Some(varRef) => ((vs, es), Right(varRef))
      case None => fail(s"var $name not declared here")

  extension [A](c: Compiler[A])
    def map[B](f: A => B): Compiler[B] =
      val (cs1, res) = c
      (cs1, res.map(f))

    def flatMap[B](f: A => Compiler[B]): Compiler[B] =
      val ((vs1, es1), res) = c
      res match
        case Right(a) => f(a)(using vs1, es1)
        case Left(err) => ((vs1, es1), Left(err))

private def mapOp(op: BinOp) = op match
  case BinOp.ADD => VmOp.Add()
  case BinOp.SUB => VmOp.Sub()
  case BinOp.MUL => VmOp.Mul()
  case BinOp.DIV => VmOp.Div()
  case BinOp.EQ => VmOp.CmpEq()
  case BinOp.NEQ => VmOp.CmpNeq()
  case BinOp.LT => VmOp.CmpLt()
  case BinOp.GT => VmOp.CmpGt()
  case BinOp.LTE => VmOp.CmpLte()
  case BinOp.GTE => VmOp.CmpGte()

private def mapOp(op: UnOp) = op match
  case UnOp.NEGATE => VmOp.Neg()
  case UnOp.NOT => VmOp.Not()
