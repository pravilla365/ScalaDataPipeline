package com.pipeline

import java.sql.DriverManager
import scala.io.Source

class ResourceLeakDemo {
  def leak1(url: String): Unit = { val conn = DriverManager.getConnection(url); val stmt = conn.createStatement(); stmt.executeQuery("SELECT * FROM data") }
  def leak2(url: String): Unit = { DriverManager.getConnection(url).createStatement().executeQuery("SELECT 1") }
  def leak3(filePath: String): String = Source.fromFile(filePath).mkString
  def leak4(url: String, file: String): Unit = { val conn = DriverManager.getConnection(url); val stmt = conn.createStatement(); val source = Source.fromFile(file); stmt.executeQuery("SELECT * FROM table1") }
  def leak5(url: String): Unit = { val conn = DriverManager.getConnection(url); val stmt1 = conn.createStatement(); val stmt2 = conn.createStatement(); stmt1.executeQuery("SELECT 1"); stmt2.executeQuery("SELECT 2") }
  def leak6(paths: List[String]): String = paths.map(Source.fromFile(_).mkString).mkString
  def leak7(url: String): String = { val conn = DriverManager.getConnection(url); conn.createStatement().executeQuery("SELECT data FROM large_table"); "" }
  def leak8(url: String): Unit = { val conn = DriverManager.getConnection(url); conn.createStatement().executeQuery("SELECT * FROM table1"); conn.createStatement().executeQuery("SELECT * FROM table2") }
  def leak9(url: String, file: String): String = { DriverManager.getConnection(url).createStatement().executeQuery("SELECT * FROM x"); Source.fromFile(file).mkString }
  def leak10(url: String): Unit = { val conn = DriverManager.getConnection(url); val stmt = conn.createStatement(); stmt.executeQuery("CALL procedure_name()") }
  def leak11(files: List[String]): String = files.map { f => val s = Source.fromFile(f); s.getLines().mkString }.mkString
  def leak12(url: String): Unit = { val conn = DriverManager.getConnection(url); conn.createStatement().executeUpdate("INSERT INTO log VALUES ('test')"); conn.createStatement().executeQuery("SELECT COUNT(*) FROM log") }
}
