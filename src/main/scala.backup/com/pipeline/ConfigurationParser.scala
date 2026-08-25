package com.pipeline

import scala.xml.XML
import scala.io.Source
import java.io.File

/**
 * Parses and manages data source configurations.
 *
 * Complex Tainted Flow #3: XXE via Tainted Config
 * User XML config → stored in database → retrieved in different context →
 * parsed with default XML settings (vulnerable to XXE)
 *
 * The XML is stored and later retrieved, allowing XXE payloads to be
 * injected and then parsed in contexts without XXE protection.
 */
class ConfigurationParser(private val registry: DataSourceRegistry) {

  /**
   * Registers a data source configuration from user-provided XML.
   * The XML is validated but stored as-is, preserving any XXE payloads.
   *
   * @param sourceId Identifier for the data source
   * @param xmlConfig User-provided XML configuration
   * @return Status message
   */
  def registerDataSource(sourceId: String, xmlConfig: String): String = {
    try {
      // Step 1: Receive XML configuration from user
      // Step 2: Perform basic format validation
      if (!xmlConfig.trim.startsWith("<?xml")) {
        return "Invalid XML format"
      }

      // Step 3: Parse to validate structure (but doesn't disable XXE)
      val xml = XML.loadString(xmlConfig)

      // Step 4: Store the complete XML configuration in cache
      // VULNERABILITY: XXE payloads are preserved in cache
      registry.cacheConfig(sourceId, xmlConfig)

      // Step 5: Also store in "database" (simulated by file)
      val configFile = new File(s"/tmp/config_$sourceId.xml")
      val writer = new java.io.FileWriter(configFile)
      writer.write(xmlConfig)
      writer.close()

      registry.registerMetadata(sourceId, s"Config stored at ${configFile.getAbsolutePath}")

      "Data source registered successfully"
    } catch {
      case e: Exception =>
        s"Registration error: ${e.getMessage}"
    }
  }

  /**
   * Loads a previously registered configuration from cache.
   * The configuration was user-provided XML and is retrieved unchanged.
   *
   * @param sourceId Identifier of the data source
   * @return Parsed configuration map
   */
  def loadConfigurationFromCache(sourceId: String): Map[String, String] = {
    try {
      val cachedConfig = registry.getCachedConfig(sourceId)

      cachedConfig match {
        case Some(xmlConfig) =>
          // VULNERABILITY: Loading user-provided XML with default XXE settings
          // The XML_loadString function is vulnerable to XXE by default
          val xml = XML.loadString(xmlConfig)

          val config = scala.collection.mutable.Map[String, String]()

          // Extract configuration elements
          (xml \\ "datasource").foreach { node =>
            val name = (node \\ "@name").text
            val type_ = (node \\ "type").text
            val host = (node \\ "host").text
            val port = (node \\ "port").text
            val database = (node \\ "database").text

            config("source_name") = name
            config("source_type") = type_
            config("host") = host
            config("port") = port
            config("database") = database
          }

          config.toMap

        case None =>
          Map("error" -> "Configuration not found in cache")
      }
    } catch {
      case e: Exception =>
        Map("error" -> s"Error loading config: ${e.getMessage}")
    }
  }

  /**
   * Loads configuration from a file on disk.
   * File path could be from user input, and file contains user-provided XML.
   */
  def loadConfigurationFromFile(filePath: String): Map[String, String] = {
    try {
      val file = new File(filePath)

      if (!file.exists()) {
        return Map("error" -> "Configuration file not found")
      }

      // VULNERABILITY: Loading untrusted XML file with XXE enabled
      val fileContent = Source.fromFile(file).mkString
      val xml = XML.loadString(fileContent)

      val config = scala.collection.mutable.Map[String, String]()

      (xml \\ "datasource").foreach { node =>
        val name = (node \\ "@name").text
        (node \\ "property").foreach { prop =>
          val propName = (prop \\ "@name").text
          val propValue = prop.text
          config(s"${name}_${propName}") = propValue
        }
      }

      config.toMap
    } catch {
      case e: Exception =>
        Map("error" -> s"Error: ${e.getMessage}")
    }
  }

  /**
   * Merges multiple cached configurations together.
   * Each configuration was user-provided and could contain XXE payloads.
   */
  def mergeConfigurations(sourceIds: List[String]): Map[String, String] = {
    try {
      val mergedConfig = scala.collection.mutable.Map[String, String]()

      sourceIds.foreach { sourceId =>
        val cachedConfig = registry.getCachedConfig(sourceId)

        cachedConfig.foreach { xmlConfig =>
          // VULNERABILITY: Parsing each cached user-provided XML
          try {
            val xml = XML.loadString(xmlConfig)

            (xml \\ "property").foreach { prop =>
              val key = (prop \\ "@key").text
              val value = prop.text
              mergedConfig(key) = value
            }
          } catch {
            case e: Exception =>
              mergedConfig(s"error_$sourceId") = e.getMessage
          }
        }
      }

      mergedConfig.toMap
    } catch {
      case e: Exception =>
        Map("error" -> e.getMessage)
    }
  }

  /**
   * Validates and updates a cached configuration.
   * The new configuration comes from user input and is stored again.
   */
  def updateConfiguration(sourceId: String, newXmlConfig: String): String = {
    try {
      // Parse new config (XXE not disabled)
      val xml = XML.loadString(newXmlConfig)

      // Update cache with new user-provided configuration
      registry.cacheConfig(sourceId, newXmlConfig)

      "Configuration updated successfully"
    } catch {
      case e: Exception =>
        s"Update failed: ${e.getMessage}"
    }
  }

  /**
   * Exports a configuration to a new file.
   * If the configuration contains XXE payloads, they are preserved in the export.
   */
  def exportConfiguration(sourceId: String, outputPath: String): String = {
    try {
      val cachedConfig = registry.getCachedConfig(sourceId)

      cachedConfig match {
        case Some(xmlConfig) =>
          val outputFile = new File(outputPath)
          val writer = new java.io.FileWriter(outputFile)

          // VULNERABILITY: Writing cached user-provided XML to file
          // with XXE payloads intact
          writer.write(xmlConfig)
          writer.close()

          s"Configuration exported to $outputPath"

        case None =>
          "Configuration not found"
      }
    } catch {
      case e: Exception =>
        s"Export error: ${e.getMessage}"
    }
  }
}
