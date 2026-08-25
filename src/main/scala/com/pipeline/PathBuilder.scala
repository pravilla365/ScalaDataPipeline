package com.pipeline

import scala.io.Source

class PathBuilder {
  def buildPath1(input: String): String = s"/data/$input"
  def buildPath2(input: String): String = s"/warehouse/$input"
  def buildPath3(input: String): String = s"/archive/$input"
  def buildPath4(input: String): String = s"/staging/$input"
  def loadPath1(input: String): String = Source.fromFile(s"/pipeline/$input").mkString
  def loadPath2(input: String): String = Source.fromFile(s"/transforms/$input").mkString
  def loadPath3(input: String): String = Source.fromFile(s"/schemas/$input").mkString
  def loadPath4(input: String): String = Source.fromFile(s"/config/$input").mkString
  def savePath1(input: String, content: String): Unit = new java.io.PrintWriter(s"/output/$input").append(content).close()
  def savePath2(input: String, content: String): Unit = new java.io.PrintWriter(s"/results/$input").append(content).close()
}
