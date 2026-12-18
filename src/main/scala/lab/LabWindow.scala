package dev.tapeline.eilend
package lab

import lexer.Token
import parser.ParserError
import typechecker.TypedProgramDef

import java.awt.{Color, Dimension, EventQueue}
import javax.swing.text.{SimpleAttributeSet, StyleConstants}
import javax.swing.*

private def emptyTab: JPanel =
  JPanel()

private def errorsTab(src: String, err: Option[LangError]): JScrollPane =
  val text = JTextPane()
  val errLabel = JTextPane()
  errLabel.setText(err match
    case Some(ParserError(pos, message, trace, committed)) =>
      s"$message\n  in ${trace.mkString(",\n  in ")}"
    case Some(otherError) => otherError.message
    case None => "no errors")
  errLabel.setEditable(false)
  text.setText(src)
  text.setEditable(false)
  err match
    case Some(err) =>
      val errSas = SimpleAttributeSet()
      StyleConstants.setBackground(errSas, Color.RED)
      StyleConstants.setUnderline(errSas, true)
      text.getStyledDocument.setCharacterAttributes(err.pos.pos, err.pos.length, errSas, false)
    case None => ()
  JScrollPane(JSplitPane(SwingConstants.HORIZONTAL, text, errLabel))

private def tokensTab(src: String, tokens: Array[Token]): JScrollPane =
  JScrollPane(TokensViewer.show(src, tokens))

private def typedAstTab(prog: TypedProgramDef): JScrollPane =
  JScrollPane(TypedAstViewer.show(prog))

class LabWindow extends JFrame:
  val tabs = JTabbedPane()
  tabs.addTab("Errors", emptyTab)
  tabs.addTab("Tokens", emptyTab)
  tabs.addTab("Typed AST", emptyTab)
  setDefaultCloseOperation(2)
  setContentPane(tabs)
  setPreferredSize(Dimension(900, 700))
  pack()
  setLocationByPlatform(true)
  setVisible(true)

  def reset(): Unit =
    tabs.setComponentAt(0, emptyTab)
    tabs.setComponentAt(1, emptyTab)
    tabs.setComponentAt(2, emptyTab)

  def showErrors(src: String, err: Option[LangError]): Unit =
    tabs.setComponentAt(0, errorsTab(src, err))

  def showTokens(src: String, tokens: Array[Token]): Unit =
    tabs.setComponentAt(1, tokensTab(src, tokens))

  def showTypedAst(prog: TypedProgramDef): Unit =
    tabs.setComponentAt(2, typedAstTab(prog))

object LabWindow:
  def create(k: LabWindow => Unit): Unit =
    EventQueue.invokeLater(() => k(new LabWindow))
