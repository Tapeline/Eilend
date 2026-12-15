package dev.tapeline.eilend
package lab

import java.awt.Dimension
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.JFrame
import javax.swing.JScrollPane
import javax.swing.JTree
import javax.swing.event.EventListenerList
import javax.swing.event.TreeModelEvent
import javax.swing.event.TreeModelListener
import javax.swing.tree.{DefaultTreeCellRenderer, TreeModel, TreePath}
import typechecker.*

object TypedAstViewer:

  def show(program: TypedProgramDef): Unit =
    showRoot(program)

  private def showRoot(root: AnyRef): Unit =
    EventQueue.invokeLater(() =>
      val tree = new JTree(new TypedAstTreeModel(root))
      tree.setCellRenderer(new DefaultTreeCellRenderer:
        override def getTreeCellRendererComponent(
          tree: JTree,
          value: Any,
          selected: Boolean,
          expanded: Boolean,
          leaf: Boolean,
          row: Int,
          hasFocus: Boolean
        ): Component =
          super.getTreeCellRendererComponent(
            tree, value, selected, expanded, leaf, row, hasFocus
          )
          value match
            case expr: TypedExpr => setText(reprLabel(expr))
            case _ => setText(value.toString)
          this
      )
      tree.setRootVisible(true)
      tree.setShowsRootHandles(true)

      val frame = new JFrame("Typed AST")
      frame.setDefaultCloseOperation(2)
      frame.setContentPane(new JScrollPane(tree))
      frame.setPreferredSize(new Dimension(900, 700))
      frame.pack()
      frame.setLocationByPlatform(true)
      frame.setVisible(true)
    )


/** TreeModel over the typed AST. Nodes are immutable, so edits are ignored. */
final class TypedAstTreeModel(root: AnyRef) extends TreeModel:

  private val listeners = new EventListenerList

  override def getRoot: AnyRef = root

  override def getChild(parent: AnyRef, index: Int): AnyRef =
    children(parent)(index)

  override def getChildCount(parent: AnyRef): Int =
    children(parent).length

  override def isLeaf(node: AnyRef): Boolean =
    children(node).isEmpty

  override def valueForPathChanged(path: TreePath, newValue: AnyRef): Unit =
    ()

  override def getIndexOfChild(parent: AnyRef, child: AnyRef): Int =
    children(parent).indexWhere(_ eq child)

  override def addTreeModelListener(listener: TreeModelListener): Unit =
    listeners.add(classOf[TreeModelListener], listener)

  override def removeTreeModelListener(listener: TreeModelListener): Unit =
    listeners.remove(classOf[TreeModelListener], listener)

  private def arrayChildren[A <: AnyRef](items: Array[A]): List[AnyRef] =
    items.iterator.map(x => x: AnyRef).toList

  private def children(node: AnyRef): List[AnyRef] =
    node match
      case TypedProgramDef(fnDefs, tyDefs, effDefs) =>
        arrayChildren(fnDefs) ++ arrayChildren(tyDefs) ++ arrayChildren(effDefs)

      case TypedFnDef(_, _, _, args, ret, eff, body) =>
        arrayChildren(args) ++ List(ret, eff, body)

      case TypedTyDef(_, _, ty) =>
        List(ty)

      case TypedEffDef(_, _, ops) =>
        arrayChildren(ops)

      case TypedOpDef(_, _, args, ret, eff) =>
        arrayChildren(args) ++ List(ret, eff)

      case TypedArgDef(_, _, ty) =>
        List(ty)

      case TypedTyExpr.Tuple(_, _, items) =>
        arrayChildren(items)

      case TypedTyExpr.Union(_, _, tys) =>
        arrayChildren(tys)

      case TypedTyExpr.Fn(_, _, args, ret, eff) =>
        arrayChildren(args) ++ List(ret, eff)

      case TypedTyExpr.Handler(_, _, _, inTy, inEff, outTy, outEff) =>
        List(inTy, inEff, outTy, outEff)

      case TypedEffTyExpr.Row(_, _, effs) =>
        arrayChildren(effs)

      case TypedExpr.Seq(_, _, exprs) =>
        arrayChildren(exprs)

      case TypedExpr.VarDecl(_, _, _, ty, value) =>
        List(ty, value)

      case TypedExpr.InferringVarDecl(_, _, _, value) =>
        List(value)

      case TypedExpr.Assign(_, _, _, value) =>
        List(value)

      case TypedExpr.While(_, _, cond, body) =>
        List(cond, body)

      case TypedExpr.If(_, _, cond, trueBranch, falseBranch) =>
        List(cond, trueBranch, falseBranch)

      case TypedExpr.Do(_, _, _, _, args) =>
        arrayChildren(args)

      case TypedExpr.HandlerDecl(_, _, _, inTy, inEff, opHandlers, retHandler) =>
        List(inTy, inEff) ++ arrayChildren(opHandlers) ++ List(retHandler)

      case TypedExpr.Handle(_, _, handler, expr) =>
        List(handler, expr)

      case TypedExpr.Tuple(_, _, items) =>
        arrayChildren(items)

      case TypedExpr.Call(_, _, fn, args) =>
        List(fn) ++ arrayChildren(args)

      case TypedExpr.Unary(_, _, _, expr) =>
        List(expr)

      case TypedExpr.Binary(_, _, _, lhs, rhs) =>
        List(lhs, rhs)

      case TypedOpHandlerDecl(_, _, _, body) =>
        List(body)

      case TypedRetHandlerDecl(_, _, body) =>
        List(body)

      case _ =>
        Nil

private def reprLabel(expr: TypedExpr): String =
  expr match
    case TypedExpr.Id(_, real, id) =>
      s"$id : $real"

    case TypedExpr.IntV(_, real, value) =>
      s"$value : $real"

    case TypedExpr.FloatV(_, real, value) =>
      s"$value : $real"

    case TypedExpr.StrV(_, real, value) =>
      s"\"$value\" : $real"

    case TypedExpr.BoolV(_, real, value) =>
      s"$value : $real"

    case TypedExpr.UnitV(_, real) =>
      s"unit: $real"

    case TypedExpr.Binary(_, real, op, _, _) =>
      s"$op : $real"

    case TypedExpr.If(_, real, _, _, _) =>
      s"if : $real"

    case TypedExpr.Call(_, real, _, _) =>
      s"call : $real"

    case TypedExpr.HandlerDecl(_, real, eff, _, _, _, _) =>
      s"handler of $eff : $real"

    case TypedExpr.Seq(_, real, _) => s"{...} : $real"
    case TypedExpr.VarDecl(_, real, name, _, _) => s"var $name : $real = "
    case TypedExpr.InferringVarDecl(_, real, name, _) => s"var $name : (inferred) $real = "
    case TypedExpr.Assign(_, real, name, _) => s"$name = ... : $real"
    case TypedExpr.While(_, real, _, _) => s"while : $real"
    case TypedExpr.Do(_, real, effName, effOp, _) => s"do $effName.$effOp : $real"
    case TypedExpr.Handle(_, real, _, _) => s"handle with : $real"
    case TypedExpr.Tuple(_, real, _) => s"(...) : $real"
    case TypedExpr.Unary(_, real, op, _) => s"$op : $real"

