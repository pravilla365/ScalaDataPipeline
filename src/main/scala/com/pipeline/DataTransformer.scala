package com.pipeline

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.DataFrame

class DataTransformer(spark: SparkSession) {

  def loadDataFromUserPath(userPath: String): DataFrame = {
    // Path Traversal vulnerability - no path validation
    val data = spark.read.csv(userPath)
    data
  }

  def processAndExecuteJob(jobScript: String): String = {
    // Command Injection - job script executed directly
    val runtime = Runtime.getRuntime
    val process = runtime.exec(Array("bash", "-c", jobScript))
    val exitCode = process.waitFor()
    s"Job executed with exit code: $exitCode"
  }

  def validateUserFilter(userFilter: String): String = {
    // LDAP Injection - filter is user-controlled
    val ldapFilter = s"(|(cn=$userFilter)(mail=$userFilter))"
    ldapFilter
  }

  def processXmlMetadata(xmlMetadata: String): Map[String, String] = {
    // XXE vulnerability - parsing untrusted XML
    try {
      val xml = scala.xml.XML.loadString(xmlMetadata)
      val result = collection.mutable.Map[String, String]()

      (xml \\ "property").foreach { node =>
        val key = (node \\ "@name").text
        val value = node.text
        result(key) = value
      }

      result.toMap
    } catch {
      case e: Exception =>
        Map("error" -> e.getMessage)
    }
  }
}
