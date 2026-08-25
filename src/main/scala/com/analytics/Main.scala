package com.analytics

object Main {
  def main(args: Array[String]): Unit = {
    println("Data Analytics Platform initialized")

    val databaseUrl = "jdbc:postgresql://localhost:5432/analytics"
    val dataService = new DataIngestionService(databaseUrl)
    val adminInterface = new AdminInterface(databaseUrl)

    println("Analytics engine ready")
  }
}
