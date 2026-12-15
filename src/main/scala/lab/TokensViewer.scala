package dev.tapeline.eilend
package lab

import typechecker.*
import lexer.Token
import lexer.Token.*

import java.awt.{Color, Component, Dimension, EventQueue}
import javax.swing.{JFrame, JScrollPane, JTextPane, JTree}
import javax.swing.event.{EventListenerList, TreeModelListener}
import javax.swing.text.{SimpleAttributeSet, StyleConstants}
import javax.swing.tree.{DefaultTreeCellRenderer, TreeModel, TreePath}

private val COLORS = Array(
  "#F8F7F4",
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

  def show(src: String, tokens: Array[Token]): Unit =
    showRoot(src, tokens)

  private def showRoot(src: String, tokens: Array[Token]): Unit =
    EventQueue.invokeLater(() =>
      val text = new JTextPane()
      text.setText(src)
      highlight(text, tokens)
      val frame = new JFrame("Typed AST")
      frame.setDefaultCloseOperation(2)
      frame.setContentPane(new JScrollPane(text))
      frame.setPreferredSize(new Dimension(900, 700))
      frame.pack()
      frame.setLocationByPlatform(true)
      frame.setVisible(true)
    )

  private def highlight(pane: JTextPane, tokens: Array[Token]): Unit =
    val doc = pane.getStyledDocument
    tokens.zipWithIndex.foreach((tok, i) =>
      doc.setCharacterAttributes(tok.pos.pos, tok.pos.length, attribColor(Color.decode(COLORS(i % COLORS.length))), true))

private def attribColor(color: Color): SimpleAttributeSet =
  val sas = new SimpleAttributeSet()
  StyleConstants.setBackground(sas, color)
  sas
