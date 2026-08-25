package com.pipeline

import java.io.File
import scala.io.Source

class FilePathResolver {
  def resolveDataPath(filename: String): String = s"/warehouse/data/$filename"
  
  def resolveStagingPath(filename: String): String = s"/staging/temp/$filename"
  
  def resolveArchivePath(filename: String): String = s"/archive/old/$filename"
  
  def loadDataFile(filename: String): String = Source.fromFile(s"/warehouse/data/$filename").mkString
  
  def loadConfigFile(filename: String): String = Source.fromFile(s"/pipeline/config/$filename").mkString
  
  def loadTransformFile(filename: String): String = Source.fromFile(s"/transformations/$filename").mkString
  
  def saveProcessedData(filename: String, content: String): Unit = new java.io.PrintWriter(s"/output/processed/$filename").append(content).close()
  
  def readBackupFile(filename: String): String = Source.fromFile(s"/backups/archive/$filename").mkString
}
