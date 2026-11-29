package dev.tapeline.eilend

import scala.reflect.ClassTag

extension [A](arr: Array[A])
  def mapM[E, B: ClassTag](f: A => Either[E, B]): Either[E, Array[B]] =
    val builder = Array.newBuilder[B]
    builder.sizeHint(arr.length)
    var i = 0
    while i < arr.length do
      f(arr(i)) match
        case Right(b)  => builder += b
        case Left(err) => return Left(err)
      i += 1
    Right(builder.result())

  def mapO[B: ClassTag](f: A => Option[B]): Option[Array[B]] =
    val builder = Array.newBuilder[B]
    builder.sizeHint(arr.length)
    var i = 0
    while i < arr.length do
      f(arr(i)) match
        case Some(b) => builder += b
        case None => return None
      i += 1
    Some(builder.result())
