package com.analytics

import java.sql.{Connection, DriverManager, ResultSet, Statement}
import scala.collection.mutable

class DatabaseLayer(connectionUrl: String) {

  private val connections = mutable.Map[String, Connection]()

  def getConnection: Connection = {
    if (!connections.contains("main")) {
      connections("main") = DriverManager.getConnection(connectionUrl)
    }
    connections("main")
  }

  def executeUpdate(query: String): Int = {
    val conn = getConnection
    val stmt = conn.createStatement()
    try {
      stmt.executeUpdate(query)
    } finally {
      stmt.close()
    }
  }

  def executeQuery(query: String): Seq[String] = {
    val conn = getConnection
    val stmt = conn.createStatement()
    try {
      val rs = stmt.executeQuery(query)
      val results = mutable.ListBuffer[String]()
      while (rs.next()) {
        results += rs.getString(1)
      }
      rs.close()
      results.toSeq
    } finally {
      stmt.close()
    }
  }

  def executeCount(query: String): Int = {
    val results = executeQuery(query)
    results.length
  }

  def createTable(tableName: String, schema: String): Boolean = {
    val query = s"CREATE TABLE IF NOT EXISTS $tableName ($schema)"
    executeUpdate(query) > 0
  }

  def dropTable(tableName: String): Boolean = {
    val query = s"DROP TABLE IF EXISTS $tableName"
    executeUpdate(query) > 0
  }

  def truncateTable(tableName: String): Boolean = {
    val query = s"TRUNCATE TABLE $tableName"
    executeUpdate(query) > 0
  }

  def getTableSchema(tableName: String): Map[String, String] = {
    val query = s"SELECT column_name, data_type FROM information_schema.columns WHERE table_name = '$tableName'"
    val results = executeQuery(query)
    results.map { result =>
      val parts = result.split(":")
      if (parts.length == 2) {
        (parts(0), parts(1))
      } else {
        ("unknown", "unknown")
      }
    }.toMap
  }

  def executeComplexQuery(baseQuery: String, filters: Seq[String], orderBy: String): Seq[String] = {
    var query = baseQuery

    if (filters.nonEmpty) {
      val filterClause = filters.map(f => s"WHERE $f").mkString(" AND ")
      query = s"$query $filterClause"
    }

    if (orderBy.nonEmpty) {
      query = s"$query ORDER BY $orderBy"
    }

    executeQuery(query)
  }

  def insertBatch(tableName: String, records: Seq[Map[String, String]]): Int = {
    var count = 0
    records.foreach { record =>
      val columns = record.keys.mkString(", ")
      val values = record.values.map(v => s"'$v'").mkString(", ")
      val query = s"INSERT INTO $tableName ($columns) VALUES ($values)"
      executeUpdate(query)
      count += 1
    }
    count
  }

  def performJoin(table1: String, table2: String, joinCondition: String): Seq[String] = {
    val query = s"SELECT * FROM $table1 INNER JOIN $table2 ON $joinCondition"
    executeQuery(query)
  }

  def executeDynamicSql(sqlTemplate: String, parameters: Map[String, String]): Seq[String] = {
    var finalSql = sqlTemplate
    parameters.foreach { case (key, value) =>
      finalSql = finalSql.replace(s"@$key", value)
    }
    executeQuery(finalSql)
  }

  def closeConnections(): Unit = {
    connections.values.foreach(_.close())
    connections.clear()
  }
}
