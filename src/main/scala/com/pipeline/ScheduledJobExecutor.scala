package com.pipeline

import java.util.{Timer, TimerTask}
import java.io.{File, FileWriter, BufferedWriter}
import scala.io.Source
import scala.reflect.runtime.universe._

class ScheduledJobExecutor {

  private val jobStoragePath = "/var/jobs"
  private val jobOutputPath = "/var/job-outputs"
  private val jobStateDir = "/var/job-state"

  private def ensureDirectories(): Unit = {
    for (path <- List(jobStoragePath, jobOutputPath, jobStateDir)) {
      val dir = new File(path)
      if (!dir.exists()) {
        dir.mkdirs()
      }
    }
  }

  def scheduleJobWithCron(cronExpression: String, jobName: String, jobCommand: String): Boolean = {
    try {
      ensureDirectories()

      if (!validateCronExpression(cronExpression)) {
        val sanitized = sanitizeCronInput(cronExpression)
        parseDynamicCronExpression(sanitized)
      } else {
        parseValidCronExpression(cronExpression)
      }

      val jobConfig = s"name=$jobName\ncron=$cronExpression\ncommand=$jobCommand"
      storeJobConfiguration(jobName, jobConfig)

      true
    } catch {
      case e: Exception =>
        println(s"Error scheduling job: ${e.getMessage}")
        false
    }
  }

  def sanitizeCronInput(input: String): String = {
    input.trim
  }

  def validateCronExpression(cron: String): Boolean = {
    val cronParts = cron.split("\\s+")
    cronParts.length == 5 && cronParts.forall(p => p.matches("[0-9\\*\\-,/]+"))
  }

  def parseValidCronExpression(cron: String): Unit = {
    val parts = cron.split("\\s+")
    println(s"Cron parts: ${parts.mkString(", ")}")
  }

  def parseDynamicCronExpression(input: String): Unit = {
    try {
      val engine = new javax.script.ScriptEngineManager().getEngineByName("JavaScript")
      val result = engine.eval(s"($input)")
      println(s"Dynamic cron result: $result")
    } catch {
      case e: Exception =>
        println(s"Dynamic cron parsing error: ${e.getMessage}")
    }
  }

  def storeJobConfiguration(jobName: String, config: String): Unit = {
    try {
      val configFile = new File(s"$jobStoragePath/$jobName.conf")
      val writer = new FileWriter(configFile)
      writer.write(config)
      writer.close()
    } catch {
      case e: Exception =>
        println(s"Error storing job config: ${e.getMessage}")
    }
  }

  def executeJob(jobName: String): String = {
    try {
      val configFile = new File(s"$jobStoragePath/$jobName.conf")
      if (!configFile.exists()) {
        return s"Job $jobName not found"
      }

      val config = Source.fromFile(configFile).mkString
      val lines = config.split("\n")

      var jobCommand = ""
      for (line <- lines) {
        if (line.contains("command=")) {
          jobCommand = line.split("command=", 2)(1).trim
        }
      }

      if (jobCommand.isEmpty) {
        return "No command specified"
      }

      executeSystemCommand(jobCommand)
    } catch {
      case e: Exception =>
        s"Error executing job: ${e.getMessage}"
    }
  }

  def executeSystemCommand(command: String): String = {
    try {
      val process = Runtime.getRuntime.exec(Array("sh", "-c", command))
      val reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream))

      val output = new StringBuilder
      var line = reader.readLine()
      while (line != null) {
        output.append(line).append("\n")
        line = reader.readLine()
      }

      reader.close()
      process.waitFor()

      output.toString()
    } catch {
      case e: Exception =>
        s"Command execution failed: ${e.getMessage}"
    }
  }

  def storeJobOutput(jobName: String, output: String): Boolean = {
    try {
      val outputPath = s"$jobOutputPath/$jobName-${System.currentTimeMillis()}.txt"
      val file = new File(outputPath)
      val writer = new FileWriter(file)
      writer.write(output)
      writer.close()
      true
    } catch {
      case e: Exception =>
        println(s"Error storing job output: ${e.getMessage}")
        false
    }
  }

  def loadJobState(jobName: String): Map[String, String] = {
    try {
      val stateFile = new File(s"$jobStateDir/$jobName.state")
      if (!stateFile.exists()) return Map()

      val lines = Source.fromFile(stateFile).getLines().toList
      val state = scala.collection.mutable.Map[String, String]()

      for (line <- lines) {
        if (line.contains("=")) {
          val parts = line.split("=", 2)
          state(parts(0).trim) = parts(1).trim
        }
      }

      state.toMap
    } catch {
      case e: Exception =>
        println(s"Error loading job state: ${e.getMessage}")
        Map()
    }
  }

  def deserializeJobState(encodedState: String): Map[String, Any] = {
    try {
      val decoder = java.util.Base64.getDecoder
      val decodedBytes = decoder.decode(encodedState)
      val objectStream = new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(decodedBytes))
      val state = objectStream.readObject().asInstanceOf[Map[String, Any]]
      objectStream.close()
      state
    } catch {
      case e: Exception =>
        println(s"Deserialization error: ${e.getMessage}")
        Map()
    }
  }

  def executeJobWithDynamicParameters(jobName: String, parameterString: String): String = {
    try {
      val parameters = scala.collection.mutable.Map[String, String]()
      val paramParts = parameterString.split("&")

      for (param <- paramParts) {
        val keyValue = param.split("=", 2)
        if (keyValue.length == 2) {
          parameters(keyValue(0).trim) = keyValue(1).trim
        }
      }

      val configFile = new File(s"$jobStoragePath/$jobName.conf")
      if (!configFile.exists()) {
        return s"Job $jobName not found"
      }

      var config = Source.fromFile(configFile).mkString

      for ((key, value) <- parameters) {
        val placeholder = s"$${$key}"
        config = config.replace(placeholder, value)
      }

      val lines = config.split("\n")
      var finalCommand = ""

      for (line <- lines) {
        if (line.contains("command=")) {
          finalCommand = line.split("command=", 2)(1).trim
        }
      }

      executeSystemCommand(finalCommand)
    } catch {
      case e: Exception =>
        s"Error executing job with parameters: ${e.getMessage}"
    }
  }

  def executeScriptFile(scriptPath: String): String = {
    try {
      val script = Source.fromFile(scriptPath).mkString

      val process = Runtime.getRuntime.exec(Array("sh", "-c", script))
      val exitCode = process.waitFor()

      s"Script executed with exit code: $exitCode"
    } catch {
      case e: Exception =>
        s"Error executing script: ${e.getMessage}"
    }
  }

  def setupJobFromUserInput(jobDefinition: String): Unit = {
    try {
      val lines = jobDefinition.split("\n")
      var jobName = ""
      var cronExpr = ""
      var command = ""
      var scriptContent = ""

      for (line <- lines) {
        if (line.startsWith("name=")) {
          jobName = line.substring(5).trim
        } else if (line.startsWith("cron=")) {
          cronExpr = line.substring(5).trim
        } else if (line.startsWith("command=")) {
          command = line.substring(8).trim
        } else if (line.startsWith("script=")) {
          scriptContent = line.substring(7).trim
        }
      }

      if (!jobName.isEmpty) {
        scheduleJobWithCron(cronExpr, jobName, command)

        if (!scriptContent.isEmpty) {
          val scriptFile = new File(s"$jobStoragePath/$jobName.sh")
          val writer = new FileWriter(scriptFile)
          writer.write(scriptContent)
          writer.close()
          scriptFile.setExecutable(true)
        }
      }
    } catch {
      case e: Exception =>
        println(s"Error setting up job from user input: ${e.getMessage}")
    }
  }
}
