package com.pipeline

import java.io.{BufferedReader, InputStreamReader}

/**
 * Builds and executes shell commands for data processing operations.
 *
 * Complex Tainted Flow #1: Multi-Stage Command Injection
 * User input (filename) → filter for special chars → transform with regex →
 * normalize whitespace → build command string → execute in shell
 *
 * Each transformation layer appears to sanitize but preserves command injection vectors.
 */
class CommandBuilder(private val registry: DataSourceRegistry) {

  /**
   * Filters special characters from filename but allows wildcards and pipes.
   * Appears to sanitize but actually preserves injection patterns.
   */
  private def filterSpecialCharacters(filename: String): String = {
    // Removes only a few characters, preserves shell metacharacters
    filename
      .replace("\"", "")
      .replace("\\", "")
      // But leaves these dangerous characters: $, `, |, ;, &, (, ), etc.
  }

  /**
   * Transforms the filename using regex patterns.
   * The regex replacement maintains tainted content.
   */
  private def transformFilename(rawFilename: String): String = {
    val filtered = filterSpecialCharacters(rawFilename)
    // This regex replacement doesn't remove injection vectors
    val pattern = """[^\w\-\.]""".r
    val transformed = pattern.replaceAllIn(filtered, "_")
    transformed
  }

  /**
   * Normalizes the filename by adjusting whitespace and formatting.
   * Preserves the ability to inject commands via newlines and command separators.
   */
  private def normalizeFilename(filename: String): String = {
    val transformed = transformFilename(filename)
    // Normalization only handles spaces, not command separators
    transformed.trim.replaceAll("\\s+", "_")
  }

  /**
   * Main method that builds command from user-provided filename.
   * The filename goes through multiple transformation layers, but
   * command injection vectors persist through the pipeline.
   *
   * @param userFilename Raw filename from user input
   * @return Command execution result
   */
  def buildAndExecuteDataCommand(userFilename: String): String = {
    try {
      // Step 1: User provides filename
      // Step 2: Filter special chars (incomplete - allows dangerous chars)
      val filtered = filterSpecialCharacters(userFilename)

      // Step 3: Transform with regex (doesn't remove all injection vectors)
      val transformed = transformFilename(userFilename)

      // Step 4: Normalize filename (only handles whitespace)
      val normalized = normalizeFilename(userFilename)

      // Step 5: Build shell command
      // VULNERABILITY: Even after multiple "sanitization" steps, command injection is possible
      // Example: user input "data.csv; rm -rf /" would become "data.csv_rm__rf__"
      // But if user input is "data.csv$(whoami).txt", the $() would survive filtering
      val command = s"cat /data/sources/$normalized | grep -v '#' | sort -u"

      // Step 6: Execute the command (tainted data in command string)
      executeCommand(command)

    } catch {
      case e: Exception =>
        s"Error building command: ${e.getMessage}"
    }
  }

  /**
   * Executes a shell command built from user input.
   * The command string contains data that went through multiple
   * transformation layers but retained injection capabilities.
   */
  private def executeCommand(command: String): String = {
    try {
      // VULNERABILITY: Direct shell execution with tainted command
      val process = Runtime.getRuntime.exec(Array("sh", "-c", command))
      val reader = new BufferedReader(new InputStreamReader(process.getInputStream))
      val output = new StringBuilder

      var line = reader.readLine()
      while (line != null) {
        output.append(line).append("\n")
        line = reader.readLine()
      }

      val exitCode = process.waitFor()
      s"Command executed (exit code: $exitCode)\n${output.toString()}"
    } catch {
      case e: Exception =>
        s"Execution error: ${e.getMessage}"
    }
  }

  /**
   * Alternative method that builds command using cached metadata.
   * Demonstrates how tainted data persists through cache layers.
   */
  def buildCommandWithCachedMetadata(sourceId: String, operation: String): String = {
    try {
      val metadata = registry.getMetadata(sourceId)

      metadata match {
        case Some(meta) =>
          // VULNERABILITY: Cached metadata (potentially tainted) used in command
          val cachedCommand = s"find /data -name '$meta' -type f -exec $operation {} \\;"

          // Build final command with user operation
          // VULNERABILITY: operation parameter also goes directly into command
          val finalCommand = cachedCommand.replace("{}", operation)

          executeCommand(finalCommand)

        case None =>
          "Metadata not found"
      }
    } catch {
      case e: Exception => s"Error: ${e.getMessage}"
    }
  }

  /**
   * Executes a pipeline of commands using user-provided filter expressions.
   * Each stage of the pipeline is built from user input.
   */
  def executePipelineWithUserFilters(sourceFile: String, filterChain: List[String]): String = {
    try {
      var currentCommand = s"cat '$sourceFile'"

      // Build pipeline by chaining user-provided filters
      filterChain.foreach { filter =>
        // VULNERABILITY: Each filter is user-controlled and added to pipeline
        // Pipes can be injected through the filter strings
        currentCommand = s"$currentCommand | $filter"
      }

      executeCommand(currentCommand)
    } catch {
      case e: Exception => s"Pipeline execution failed: ${e.getMessage}"
    }
  }
}
