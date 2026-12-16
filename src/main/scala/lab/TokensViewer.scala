package dev.tapeline.eilend
package lab

import typechecker.*
import lexer.Token
import lexer.Token.*

import java.awt.event.MouseEvent
import java.awt.{Color, Component, Dimension, EventQueue, Font}
import javax.swing.{JFrame, JScrollPane, JTextPane, JTree, ToolTipManager}
import javax.swing.event.{EventListenerList, TreeModelListener}
import javax.swing.text.{SimpleAttributeSet, StyleConstants}
import javax.swing.tree.{DefaultTreeCellRenderer, TreeModel, TreePath}

private val COLORS = Array(
  "#EFE9DF",
  "#E4E8EC",
  "#F6F0D4",
  "#F9E7D8",
  "#F6E1E6",
  "#E3E2F7",
  "#DCE7F5",
  "#DCEEEB",
  "#DFECE4"
)

object TokensViewer:

  def show(src: String, tokens: Array[Token]): JTextPane =
    val text = TokenTextPane()
    text.setText(src)
    text.setFont(text.getFont.deriveFont(16f))
    text.highlight(tokens)
    text

private def tokenAttrib(color: Color, tok: Token): SimpleAttributeSet =
  val sas = SimpleAttributeSet()
  StyleConstants.setBackground(sas, color)
  sas.addAttribute("tok", s"${tok.getClass.getSimpleName}")
  sas

private class TokenTextPane extends JTextPane:
  ToolTipManager.sharedInstance().registerComponent(this)

  def highlight(tokens: Array[Token]): Unit =
    val doc = getStyledDocument
    tokens.zipWithIndex.foreach((tok, i) =>
      doc.setCharacterAttributes(
        tok.pos.pos, tok.pos.length,
        tokenAttrib(Color.decode(COLORS(i % COLORS.length)), tok), false
      )
    )

  override def getToolTipText(event: MouseEvent): String =
    val pos = viewToModel2D(event.getPoint)
    if pos >= 0 && pos < getDocument.getLength then
      getStyledDocument.getCharacterElement(pos).getAttributes.getAttribute("tok") match {
        case null => ""
        case obj => obj.toString
      }
    else
      ""
