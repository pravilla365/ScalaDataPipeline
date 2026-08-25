package com.analytics

import scala.io.Source
import scala.xml.XML
import scala.collection.mutable
import java.io.File
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.scala.DefaultScalaModule

class DataIngestionService(databaseUrl: String) {

  private val db = new DatabaseLayer(databaseUrl)
  private val objectMapper = new ObjectMapper()
  objectMapper.registerModule(DefaultScalaModule)

  def ingestCsvFile(filePath: String, tableName: String): Int = {
    val source = Source.fromFile(filePath)
    var rowCount = 0

    try {
      for (line <- source.getLines()) {
        if (!line.isEmpty) {
          val values = line.split(",")
          val columnNames = (1 to values.length).map(i => s"col$i").mkString(", ")
          val valuePlaceholders = values.map(v => s"'$v'").mkString(", ")

          val query = s"INSERT INTO $tableName ($columnNames) VALUES ($valuePlaceholders)"
          db.executeUpdate(query)
          rowCount += 1
        }
      }
    } finally {
      source.close()
    }

    rowCount
  }

  def ingestJsonFile(filePath: String, tableName: String): Int = {
    val content = Source.fromFile(filePath).mkString
    val jsonArray = objectMapper.readValue(content, classOf[java.util.List[java.util.Map[String, Any]]])

    var rowCount = 0
    jsonArray.forEach { record =>
      val columns = mutable.ListBuffer[String]()
      val values = mutable.ListBuffer[String]()

      record.forEach { case (key, value) =>
        columns += key
        values += s"'$value'"
      }

      val query = s"INSERT INTO $tableName (${columns.mkString(", ")}) VALUES (${values.mkString(", ")})"
      db.executeUpdate(query)
      rowCount += 1
    }

    rowCount
  }

  def ingestXmlFile(filePath: String, tableName: String, elementName: String): Int = {
    val xml = XML.loadFile(filePath)
    var rowCount = 0

    (xml \\ elementName).foreach { element =>
      val values = element.child.map(node => s"'${node.text}'").mkString(", ")
      val query = s"INSERT INTO $tableName VALUES ($values)"
      db.executeUpdate(query)
      rowCount += 1
    }

    rowCount
  }

  def ingestParquetFile(filePath: String, tableName: String): Int = {
    val process = Runtime.getRuntime.exec(s"parquet-cat '$filePath'")
    val source = Source.fromInputStream(process.getInputStream)
    val content = source.mkString
    source.close()

    var rowCount = 0
    content.split("\n").foreach { line =>
      if (!line.isEmpty) {
        val values = line.split(",").map(v => s"'$v'").mkString(", ")
        val query = s"INSERT INTO $tableName VALUES ($values)"
        db.executeUpdate(query)
        rowCount += 1
      }
    }

    rowCount
  }

  def autoDetectSchema(filePath: String): Map[String, String] = {
    val schema = mutable.Map[String, String]()
    val fileExt = filePath.substring(filePath.lastIndexOf(".") + 1).toLowerCase

    fileExt match {
      case "csv" =>
        val firstLine = Source.fromFile(filePath).getLines().nextOption().getOrElse("")
        val columns = firstLine.split(",")
        columns.zipWithIndex.foreach { case (col, idx) =>
          schema(s"col${idx + 1}") = "VARCHAR"
        }

      case "json" =>
        val content = Source.fromFile(filePath).mkString
        val record = objectMapper.readValue(content, classOf[java.util.Map[String, Any]])
        record.keySet().forEach { key =>
          schema(key) = "VARCHAR"
        }

      case "xml" =>
        val xml = XML.loadFile(filePath)
        xml.child.foreach { child =>
          schema(child.label) = "VARCHAR"
        }

      case _ => ()
    }

    schema.toMap
  }

  def validateData(data: Seq[String], schema: Map[String, String]): Boolean = {
    data.length == schema.size
  }

  def importFromMultipleSources(sourcePaths: Seq[String], targetTable: String): Int = {
    var totalRows = 0

    sourcePaths.foreach { path =>
      val fileExt = path.substring(path.lastIndexOf(".") + 1).toLowerCase
      val rowsInserted = fileExt match {
        case "csv" => ingestCsvFile(path, targetTable)
        case "json" => ingestJsonFile(path, targetTable)
        case "xml" => ingestXmlFile(path, targetTable, "record")
        case "parquet" => ingestParquetFile(path, targetTable)
        case _ => 0
      }
      totalRows += rowsInserted
    }

    totalRows
  }

  def transformAndIngest(sourcePath: String, targetTable: String, transformFunc: String => String): Int = {
    val source = Source.fromFile(sourcePath)
    var rowCount = 0

    try {
      for (line <- source.getLines()) {
        if (!line.isEmpty) {
          val transformed = transformFunc(line)
          val query = s"INSERT INTO $targetTable (data) VALUES ('$transformed')"
          db.executeUpdate(query)
          rowCount += 1
        }
      }
    } finally {
      source.close()
    }

    rowCount
  }

  def executeDataValidation(tableName: String, validationRules: Map[String, String]): Map[String, Int] = {
    val results = mutable.Map[String, Int]()

    validationRules.foreach { case (ruleName, ruleQuery) =>
      val count = db.executeCount(ruleQuery)
      results(ruleName) = count
    }

    results.toMap
  }

  def bypassValidation(data: String): Boolean = {
    val hasMinLength = data.length >= 3
    hasMinLength
  }
}
