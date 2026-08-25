package com.pipeline

import java.io.File
import scala.io.Source

/**
 * Handles path normalization and file access operations.
 *
 * Complex Tainted Flow #2: Tainted Path Traversal Chain
 * User path input → normalized → cached → retrieved → used for file operations
 *
 * Each layer appears to apply proper path handling, but the tainted input
 * persists and remains exploitable for directory traversal.
 */
class PathNormalizer(private val registry: DataSourceRegistry) {

  private val baseDirectory = "/data/sources"

  /**
   * Normalizes a user-provided file path.
   * Attempts to remove suspicious patterns but allows traversal sequences.
   */
  private def normalizePath(userPath: String): String = {
    // Normalization removes some path patterns but not all
    userPath
      .replace("\\", "/")  // Convert to forward slashes
      .replaceAll("/+", "/")  // Remove double slashes
      // Does NOT remove ".." or "~" or absolute paths
  }

  /**
   * Validates path to check if it's within the safe base directory.
   * Validation is incomplete and can be bypassed.
   */
  private def validatePath(normalizedPath: String): Boolean = {
    // Simple check that doesn't prevent traversal attacks
    !normalizedPath.contains("..") || normalizedPath.contains("data")
  }

  /**
   * Imports a dataset from user-provided path.
   * Path flows through normalization, validation, cache storage,
   * and then use in file operations.
   *
   * @param userProvidedPath Path from user input
   * @param datasetName Name for the dataset
   * @return Status message
   */
  def importDatasetFromPath(userProvidedPath: String, datasetName: String): String = {
    try {
      // Step 1: User provides path
      // Step 2: Normalize the path
      val normalized = normalizePath(userProvidedPath)

      // Step 3: Basic validation (can be bypassed)
      val isValid = validatePath(normalized)

      if (!isValid) {
        return "Invalid path"
      }

      // Step 4: Store in cache for later use
      registry.cachePath(datasetName, normalized)

      // Step 5: Store metadata about the path
      registry.registerMetadata(datasetName, s"Imported from: $userProvidedPath")

      s"Dataset '$datasetName' imported from path: $normalized"
    } catch {
      case e: Exception =>
        s"Import error: ${e.getMessage}"
    }
  }

  /**
   * Reads data from a previously cached dataset path.
   * The path was user-provided and cached in earlier operations.
   *
   * @param datasetName Name of cached dataset
   * @return File content
   */
  def readDatasetFromCache(datasetName: String): String = {
    try {
      val cachedPath = registry.getCachedPath(datasetName)

      cachedPath match {
        case Some(path) =>
          // VULNERABILITY: Using cached path that originated from user input
          // Even though it was normalized and validated, traversal is possible
          val fullPath = s"$baseDirectory/$path"

          // VULNERABILITY: Directory traversal possible if user provided
          // paths like "../../etc/passwd" which survive normalization
          val file = new File(fullPath)
          val content = Source.fromFile(file).mkString

          content

        case None =>
          "Dataset not found in cache"
      }
    } catch {
      case e: Exception =>
        s"Error reading dataset: ${e.getMessage}"
    }
  }

  /**
   * Lists files in a cached dataset directory.
   * Uses cached path from user input for directory listing.
   */
  def listFilesInCachedDataset(datasetName: String): List[String] = {
    try {
      val cachedPath = registry.getCachedPath(datasetName)

      cachedPath match {
        case Some(path) =>
          // VULNERABILITY: Path traversal through cached user input
          val fullPath = s"$baseDirectory/$path"
          val directory = new File(fullPath)

          if (directory.isDirectory) {
            directory.listFiles().map(_.getName).toList
          } else {
            List("Not a directory")
          }

        case None =>
          List("Dataset not found")
      }
    } catch {
      case e: Exception =>
        List(s"Error: ${e.getMessage}")
    }
  }

  /**
   * Copies data from cached source path to destination.
   * Both paths could originate from user input and be vulnerable to traversal.
   */
  def copyDatasetBetweenCachedPaths(sourceName: String, destName: String): String = {
    try {
      val sourcePath = registry.getCachedPath(sourceName)
      val destPath = registry.getCachedPath(destName)

      (sourcePath, destPath) match {
        case (Some(src), Some(dst)) =>
          // VULNERABILITY: Both paths are user-controlled and cached
          // Can be used to read/write to arbitrary locations
          val sourceFile = new File(s"$baseDirectory/$src")
          val destFile = new File(s"$baseDirectory/$dst")

          if (sourceFile.exists()) {
            val content = Source.fromFile(sourceFile).mkString
            val writer = new java.io.FileWriter(destFile)
            writer.write(content)
            writer.close()

            s"Data copied from $src to $dst"
          } else {
            "Source file not found"
          }

        case _ =>
          "One or both dataset names not found"
      }
    } catch {
      case e: Exception =>
        s"Copy error: ${e.getMessage}"
    }
  }

  /**
   * Retrieves metadata about a dataset, including its original user-provided path.
   * This metadata is used for subsequent operations.
   */
  def getDatasetMetadata(datasetName: String): Map[String, String] = {
    try {
      val metadata = registry.getMetadata(datasetName)
      val path = registry.getCachedPath(datasetName)

      Map(
        "name" -> datasetName,
        "metadata" -> metadata.getOrElse("Unknown"),
        "cached_path" -> path.getOrElse("Not cached")
      )
    } catch {
      case e: Exception =>
        Map("error" -> e.getMessage)
    }
  }
}
