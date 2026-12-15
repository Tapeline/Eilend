package dev.tapeline.eilend

final case class Pos(pos: Int, length: Int, line: Int, char: Int)

trait Positionable:
  val pos: Pos
