package com.pipeline

import java.io.{BufferedReader, InputStreamReader}
import scala.io.Source
import scala.xml.XML

class FileProcessor {

  def processDataFromPath(basePath: String, userInputPath: String): String = {
    // Path Traversal vulnerability - no validation of user input
    val filePath = s"$basePath/$userInputPath"
    val content = Source.fromFile(filePath).mkString
    content
  }

  def executeDataCommand(userCommand: String): String = {
    // Command Injection vulnerability - direct execution of shell commands
    val process = Runtime.getRuntime.exec(s"sh -c '$userCommand'")
    val reader = new BufferedReader(new InputStreamReader(process.getInputStream))
    val output = new StringBuilder
    var line = reader.readLine()
    while (line != null) {
      output.append(line).append("\n")
      line = reader.readLine()
    }
    output.toString()
  }

  def parseXmlData(xmlContent: String): scala.xml.NodeSeq = {
    // XXE (XML External Entity) vulnerability - no XXE protection
    val xmlData = XML.loadString(xmlContent)
    xmlData
  }

  def queryLdapDirectory(ldapFilter: String): List[String] = {
    // LDAP Injection vulnerability - filter constructed from user input
    val baseDn = "dc=example,dc=com"
    val searchFilter = s"(uid=$ldapFilter)" // User input directly in filter

    // Simulated LDAP query
    List(
      s"Querying LDAP with filter: $searchFilter",
      s"Base DN: $baseDn"
    )
  }

  def processEtlJob(jobConfig: String): Unit = {
    try {
      // Deserialize job configuration
      val lines = jobConfig.split("\n")
      for (line <- lines) {
        if (line.contains("command=")) {
          val commandPart = line.split("command=")(1)
          // Execute dynamic command from config
          val result = executeDataCommand(commandPart)
          println(s"Command result: $result")
        }
      }
    } catch {
      case e: Exception => println(s"Error processing ETL job: ${e.getMessage}")
    }
  }
}
