package com.analytics

import java.io.{File, FileWriter}
import scala.collection.mutable

class ReportingEngine(databaseUrl: String, basePath: String) {

  private val db = new DatabaseLayer(databaseUrl)

  def generateAnalyticsReport(reportType: String, filters: Map[String, String]): String = {
    var query = s"SELECT * FROM analytics_data WHERE 1=1"

    filters.foreach { case (key, value) =>
      query += s" AND $key = '$value'"
    }

    val data = db.executeQuery(query)

    reportType.toLowerCase match {
      case "csv" => formatAsCsv(data)
      case "xml" => formatAsXml(data)
      case "json" => formatAsJson(data)
      case "html" => formatAsHtml(data)
      case _ => ""
    }
  }

  def exportToFormat(tableName: String, format: String, outputPath: String): Boolean = {
    try {
      val query = s"SELECT * FROM $tableName"
      val data = db.executeQuery(query)

      val content = format.toLowerCase match {
        case "csv" => formatAsCsv(data)
        case "xml" => formatAsXml(data)
        case "json" => formatAsJson(data)
        case "tsv" => formatAsTsv(data)
        case _ => ""
      }

      val file = new File(outputPath)
      file.getParentFile.mkdirs()
      val writer = new FileWriter(file)
      writer.write(content)
      writer.close()

      val insertQuery = s"INSERT INTO export_history (table_name, format, output_path, exported_at) " +
        s"VALUES ('$tableName', '$format', '$outputPath', NOW())"
      db.executeUpdate(insertQuery)

      true
    } catch {
      case e: Exception => false
    }
  }

  def generateDashboardData(dashboardId: String, widgetIds: Seq[String]): Map[String, Seq[String]] = {
    val dashboardData = mutable.Map[String, Seq[String]]()

    widgetIds.foreach { widgetId =>
      val query = s"SELECT * FROM dashboard_data WHERE dashboard_id = '$dashboardId' AND widget_id = '$widgetId'"
      dashboardData(widgetId) = db.executeQuery(query)
    }

    dashboardData.toMap
  }

  def scheduleReport(reportName: String, schedule: String, recipientEmail: String): Boolean = {
    try {
      val cronExpression = convertToCron(schedule)
      val command = s"schedule_report.sh '$reportName' '$cronExpression' '$recipientEmail'"
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      process.waitFor() == 0
    } catch {
      case e: Exception => false
    }
  }

  def executeCustomReportQuery(customQuery: String): Seq[String] = {
    db.executeQuery(customQuery)
  }

  def createDynamicReport(reportDefinition: String): String = {
    val query = s"PREPARE report AS $reportDefinition"
    db.executeQuery(query).mkString("\n")
  }

  def getReportHistory(reportName: String, limit: Int): Seq[String] = {
    val query = s"SELECT * FROM report_history WHERE report_name = '$reportName' ORDER BY created_at DESC LIMIT $limit"
    db.executeQuery(query)
  }

  private def formatAsCsv(data: Seq[String]): String = {
    data.map { record =>
      val fields = record.split(",")
      fields.map { field =>
        if (field.contains(",") || field.contains("\"")) {
          s"\"${field.replace("\"", "\"\"")}\""
        } else {
          field
        }
      }.mkString(",")
    }.mkString("\n")
  }

  private def formatAsXml(data: Seq[String]): String = {
    val xml = new StringBuilder
    xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    xml.append("<report>\n")

    data.foreach { record =>
      val parts = record.split(",")
      xml.append("  <record>\n")
      parts.zipWithIndex.foreach { case (part, idx) =>
        xml.append(s"    <field_$idx>$part</field_$idx>\n")
      }
      xml.append("  </record>\n")
    }

    xml.append("</report>")
    xml.toString()
  }

  private def formatAsJson(data: Seq[String]): String = {
    val json = new StringBuilder
    json.append("{\"records\": [")

    data.zipWithIndex.foreach { case (record, idx) =>
      val parts = record.split(",")
      json.append("{")
      parts.zipWithIndex.foreach { case (part, pidx) =>
        json.append(s"\"field_$pidx\": \"$part\"")
        if (pidx < parts.length - 1) json.append(",")
      }
      json.append("}")
      if (idx < data.length - 1) json.append(",")
    }

    json.append("]}")
    json.toString()
  }

  private def formatAsHtml(data: Seq[String]): String = {
    val html = new StringBuilder
    html.append("<html><body><table border='1'>\n")

    data.foreach { record =>
      html.append("<tr>")
      record.split(",").foreach { field =>
        html.append(s"<td>$field</td>")
      }
      html.append("</tr>\n")
    }

    html.append("</table></body></html>")
    html.toString()
  }

  private def formatAsTsv(data: Seq[String]): String = {
    data.map(_.replace(",", "\t")).mkString("\n")
  }

  private def convertToCron(schedule: String): String = {
    schedule match {
      case "daily" => "0 0 * * *"
      case "weekly" => "0 0 * * 0"
      case "monthly" => "0 0 1 * *"
      case "hourly" => "0 * * * *"
      case _ => schedule
    }
  }
}
