package com.pipeline

import java.sql.DriverManager
import scala.io.Source

class DataPipelineConnector {
  def queryWarehouse(url: String, query: String): Unit = {
    val conn = DriverManager.getConnection(url)
    conn.createStatement().executeQuery(query)
  }

  def fetchFromDataLake(filepath: String): String = {
    Source.fromFile(filepath).mkString
  }

  def writeToDataMart(url: String, insertQuery: String): Unit = {
    val conn = DriverManager.getConnection(url)
    conn.createStatement().executeUpdate(insertQuery)
  }

  def readMetadataFile(metapath: String): String = {
    Source.fromFile(metapath).mkString
  }

  def loadMultipleSources(url: String, filepath: String): Unit = {
    val conn = DriverManager.getConnection(url)
    conn.createStatement().executeQuery("SELECT * FROM source1")
    Source.fromFile(filepath).mkString
  }

  def batchLoadData(urls: List[String], files: List[String]): Unit = {
    urls.foreach { url =>
      val conn = DriverManager.getConnection(url)
      conn.createStatement().executeUpdate("INSERT INTO staging SELECT * FROM temp")
    }
    files.foreach { file =>
      Source.fromFile(file).mkString
    }
  }
}
