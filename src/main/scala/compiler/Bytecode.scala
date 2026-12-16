package dev.tapeline.eilend
package compiler

type VarRef = Int
type CpRef = Int
type Executable = Seq[VmOp]
type VmConst = String

final case class VmProgram(fnDefs: Array[VmFn], constantPool: Seq[VmConst])

final case class VmFn(cpRef: CpRef, executable: Executable)

enum VmOp:
  case PushBool(v: Boolean)
  case PushInt(v: Int)
  case PushFloat(v: Float)
  case PushStr(cpRef: CpRef)
  case PushUnit()
  case Pop()

  case Store(ref: VarRef)
  case Load(ref: VarRef)

  case Call(arity: Int)
  case Handle(arity: Int)

  case Add()
  case Sub()
  case Mul()
  case Div()
  case Concat()
  case Neg()
  case Not()

  case CmpLt()
  case CmpGt()
  case CmpLte()
  case CmpGte()
  case CmpEq()
  case CmpNeq()

  case MkTuple(len: Int)

