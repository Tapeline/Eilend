package dev.tapeline.eilend
package lab

import dev.tapeline.eilend.lexer.Token
import dev.tapeline.eilend.typechecker.TypedProgramDef

import java.awt.{Color, Dimension, EventQueue}
import javax.swing.text.{SimpleAttributeSet, StyleConstants}
import javax.swing.{BoxLayout, JFrame, JLabel, JPanel, JScrollPane, JSplitPane, JTabbedPane, JTextPane, SwingConstants}

private def emptyTab: JPanel =
  JPanel()

private def errorsTab(src: String, err: Option[LangError]): JScrollPane =
  val text = JTextPane()
  val errLabel = JLabel(err match
    case Some(value) => value.message
    case None => "no errors")
  text.setText(src)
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
