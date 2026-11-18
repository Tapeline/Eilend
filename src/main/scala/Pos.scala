package dev.tapeline.eilend

final case class Pos(val pos: Int, val line: Int, val char: Int)

trait Positionable:
  val pos: Pos
