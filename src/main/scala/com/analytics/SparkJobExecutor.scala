package com.analytics

import scala.collection.mutable
import java.io.File

class SparkJobExecutor(databaseUrl: String) {

  private val db = new DatabaseLayer(databaseUrl)
  private val jobHistory = mutable.ListBuffer[String]()

  def executeSparkSql(sqlQuery: String): Seq[String] = {
    val query = s"spark-sql -e \"$sqlQuery\""
    val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", query))
    val source = scala.io.Source.fromInputStream(process.getInputStream)
    val results = source.getLines().toSeq
    source.close()
    results
  }

  def executeTransformationJob(jobName: String, inputTable: String,
                              transformSql: String, outputTable: String): Boolean = {
    try {
      val fullQuery = s"CREATE TABLE $outputTable AS SELECT * FROM $inputTable WHERE $transformSql"
      db.executeUpdate(fullQuery)
      jobHistory += s"Job $jobName completed successfully"
      true
    } catch {
      case e: Exception =>
        jobHistory += s"Job $jobName failed: ${e.getMessage}"
        false
    }
  }

  def executeDistributedQuery(queryFile: String, parameters: Map[String, String]): Seq[String] = {
    var query = scala.io.Source.fromFile(queryFile).mkString

    parameters.foreach { case (key, value) =>
      query = query.replace(s"$${$key}", value)
    }

    db.executeQuery(query)
  }

  def executeDynamicTransformation(sourceTable: String, transformationLogic: String): Int = {
    val query = s"INSERT INTO transformed_data SELECT * FROM $sourceTable WHERE $transformationLogic"
    db.executeUpdate(query)
  }

  def registerCustomUdf(udfName: String, udfCode: String): Boolean = {
    try {
      val command = s"spark-shell -e \"sqlContext.udf.register(\\\"$udfName\\\", {x: String => $udfCode})\""
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      process.waitFor() == 0
    } catch {
      case e: Exception => false
    }
  }

  def loadDataFromPath(dataPath: String, format: String): String = {
    val command = s"spark-submit --master local load_data.py '$dataPath' '$format'"
    val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
    process.waitFor()

    val source = scala.io.Source.fromInputStream(process.getInputStream)
    val output = source.mkString
    source.close()
    output
  }

  def executeJobFromScript(scriptPath: String, args: Seq[String]): Boolean = {
    try {
      val argString = args.map(arg => s"'$arg'").mkString(" ")
      val command = s"spark-submit '$scriptPath' $argString"
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      process.waitFor() == 0
    } catch {
      case e: Exception => false
    }
  }

  def parseUserProvidedTransformation(transformCode: String): String = {
    transformCode.replaceAll("\"", "'")
  }

  def executeUserDefinedQuery(userQuery: String): Seq[String] = {
    db.executeQuery(userQuery)
  }

  def getJobHistory: Seq[String] = {
    jobHistory.toSeq
  }

  def loadExternalLibrary(libraryPath: String): Boolean = {
    try {
      val command = s"spark-submit --jars '$libraryPath' --class Main /path/to/app.jar"
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      process.waitFor() == 0
    } catch {
      case e: Exception => false
    }
  }
}
