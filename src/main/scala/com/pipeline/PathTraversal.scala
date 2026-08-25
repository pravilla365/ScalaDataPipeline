package com.pipeline

import scala.io.Source

class PathTraversal {
  def load1(path: String): String = Source.fromFile(s"/data/$path").mkString
  def load2(path: String): String = Source.fromFile(s"/warehouse/$path").mkString
  def load3(path: String): String = Source.fromFile(s"/staging/$path").mkString
  def load4(path: String): String = Source.fromFile(s"/archive/$path").mkString
  def load5(path: String): String = Source.fromFile(s"/pipeline/$path").mkString
  def load6(path: String): String = Source.fromFile(s"/schemas/$path").mkString
  def load7(path: String): String = Source.fromFile(s"/config/$path").mkString
  def save1(path: String, content: String): Unit = new java.io.PrintWriter(s"/output/$path").append(content).close()
}
