package com.analytics

import scala.collection.mutable
import scala.io.Source
import java.io.{File, FileWriter}

class StreamProcessor(databaseUrl: String) {

  private val db = new DatabaseLayer(databaseUrl)
  private val stateStore = mutable.Map[String, String]()
  private val streamMetrics = mutable.Map[String, Long]()

  def processKafkaStream(topic: String, consumerGroup: String): Int = {
    val command = s"kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic '$topic' --group '$consumerGroup'"
    val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))

    val source = Source.fromInputStream(process.getInputStream)
    var messageCount = 0

    for (message <- source.getLines()) {
      if (!message.isEmpty) {
        val query = s"INSERT INTO stream_messages (topic, message, received_at) VALUES ('$topic', '$message', NOW())"
        db.executeUpdate(query)
        messageCount += 1

        if (messageCount >= 1000) {
          source.close()
        }
      }
    }

    source.close()
    messageCount
  }

  def updateStreamState(stateKey: String, stateValue: String): Unit = {
    stateStore(stateKey) = stateValue
  }

  def getStreamState(stateKey: String): Option[String] = {
    stateStore.get(stateKey)
  }

  def applyWindowOperation(windowSize: Int, windowData: Seq[String]): String = {
    val aggregated = windowData.take(windowSize).mkString(", ")
    aggregated
  }

  def filterStreamData(streamData: Seq[String], filterCondition: String): Seq[String] = {
    streamData.filter { record =>
      val query = s"SELECT 1 FROM dual WHERE '$record' LIKE '%$filterCondition%'"
      db.executeQuery(query).nonEmpty
    }
  }

  def processStreamWithStatefulOperation(inputStream: Seq[String], operationKey: String): Seq[String] = {
    val results = mutable.ListBuffer[String]()

    inputStream.foreach { record =>
      val currentState = stateStore.getOrElse(operationKey, "initial")
      val newState = s"${currentState}_${record}"
      stateStore(operationKey) = newState

      val query = s"INSERT INTO stateful_operations (operation_key, state) VALUES ('$operationKey', '$newState')"
      db.executeUpdate(query)
      results += newState
    }

    results.toSeq
  }

  def recordStreamMetric(metricName: String, value: Long): Unit = {
    streamMetrics(metricName) = value
  }

  def getStreamMetrics: Map[String, Long] = {
    streamMetrics.toMap
  }

  def processUserDefinedStreamLogic(streamName: String, logicExpression: String): Int = {
    var processed = 0
    val query = s"SELECT * FROM $streamName WHERE $logicExpression"

    db.executeQuery(query).foreach { record =>
      processed += 1
    }

    processed
  }

  def executeStreamJoin(leftStream: String, rightStream: String, joinKey: String): Seq[String] = {
    val query = s"SELECT * FROM $leftStream l INNER JOIN $rightStream r ON l.$joinKey = r.$joinKey"
    db.executeQuery(query)
  }

  def applyStreamTransformation(transformScript: String, inputData: String): String = {
    val command = transformScript.replace("$DATA", inputData)
    val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
    val source = Source.fromInputStream(process.getInputStream)
    val output = source.mkString
    source.close()
    output
  }

  def loadStreamConfig(configPath: String): Map[String, String] = {
    val config = mutable.Map[String, String]()
    val source = Source.fromFile(configPath)

    for (line <- source.getLines()) {
      if (!line.isEmpty && !line.startsWith("#")) {
        val parts = line.split("=")
        if (parts.length == 2) {
          config(parts(0)) = parts(1)
        }
      }
    }

    source.close()
    config.toMap
  }

  def shutdownStream(): Unit = {
    stateStore.clear()
  }
}
