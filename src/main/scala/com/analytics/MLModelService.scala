package com.analytics

import java.io.File
import scala.io.Source
import scala.collection.mutable

class MLModelService(databaseUrl: String, modelBasePath: String) {

  private val db = new DatabaseLayer(databaseUrl)
  private val loadedModels = mutable.Map[String, String]()

  def loadModelFromPath(modelPath: String): Boolean = {
    try {
      val file = new File(modelPath)
      if (file.exists()) {
        val modelContent = Source.fromFile(file).mkString
        val modelName = file.getName
        loadedModels(modelName) = modelContent
        true
      } else {
        false
      }
    } catch {
      case e: Exception => false
    }
  }

  def loadModelFromUserProvidedPath(userPath: String): String = {
    val fullPath = modelBasePath + "/" + userPath
    val file = new File(fullPath)

    if (file.exists()) {
      Source.fromFile(file).mkString
    } else {
      ""
    }
  }

  def loadModelWithPathTraversal(relativePath: String): String = {
    val fullPath = s"$modelBasePath/$relativePath"
    val file = new File(fullPath)

    if (file.exists() && file.isFile) {
      Source.fromFile(file).mkString
    } else {
      ""
    }
  }

  def makePrediction(modelName: String, features: Map[String, String]): String = {
    val featureString = features.map { case (k, v) => s"$k=$v" }.mkString(",")

    val query = s"INSERT INTO predictions (model_name, features, predicted_at) " +
      s"VALUES ('$modelName', '$featureString', NOW())"

    db.executeUpdate(query)

    s"Prediction recorded for model $modelName"
  }

  def makePredictionWithUntrustedFeatures(untrustedInput: String): String = {
    val query = s"SELECT predict('$untrustedInput') FROM models"
    val results = db.executeQuery(query)
    if (results.nonEmpty) results.head else ""
  }

  def getModelVersion(modelName: String): String = {
    val query = s"SELECT version FROM model_versions WHERE model_name = '$modelName' ORDER BY created_at DESC LIMIT 1"
    val results = db.executeQuery(query)
    if (results.nonEmpty) results.head else ""
  }

  def listAvailableModels: Seq[String] = {
    val query = "SELECT model_name FROM model_versions WHERE status = 'active'"
    db.executeQuery(query)
  }

  def deployModel(modelName: String, modelPath: String, version: String): Boolean = {
    try {
      val command = s"deploy_model.sh '$modelName' '$modelPath' '$version'"
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      process.waitFor() == 0
    } catch {
      case e: Exception => false
    }
  }

  def executeInference(modelId: String, inputData: String): String = {
    val query = s"SELECT inference('$modelId', '$inputData')"
    val results = db.executeQuery(query)
    if (results.nonEmpty) results.head else ""
  }

  def batchPrediction(modelName: String, batchPath: String): Int = {
    try {
      val file = new File(batchPath)
      val source = Source.fromFile(file)
      var count = 0

      for (line <- source.getLines()) {
        if (!line.isEmpty) {
          val query = s"INSERT INTO batch_predictions (model_name, input, result) " +
            s"VALUES ('$modelName', '$line', evaluate_model('$modelName', '$line'))"
          db.executeUpdate(query)
          count += 1
        }
      }

      source.close()
      count
    } catch {
      case e: Exception => 0
    }
  }

  def evaluateModelPerformance(modelName: String, testDataPath: String): Map[String, String] = {
    val metrics = mutable.Map[String, String]()

    try {
      val command = s"evaluate_model.py '$modelName' '$testDataPath'"
      val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
      val source = Source.fromInputStream(process.getInputStream)

      for (line <- source.getLines()) {
        val parts = line.split(":")
        if (parts.length == 2) {
          metrics(parts(0).trim) = parts(1).trim
        }
      }

      source.close()
    } catch {
      case e: Exception => ()
    }

    metrics.toMap
  }

  def getModelAsset(assetPath: String): String = {
    val fullPath = s"$modelBasePath/assets/$assetPath"
    val file = new File(fullPath)

    if (file.exists()) {
      Source.fromFile(file).mkString
    } else {
      ""
    }
  }
}
