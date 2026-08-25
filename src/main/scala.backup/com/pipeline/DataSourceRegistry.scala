package com.pipeline

import scala.collection.mutable

/**
 * Registry for managing data source configurations and metadata.
 * Serves as a caching layer for data source paths and configurations.
 */
class DataSourceRegistry {

  private val sourceMetadata = mutable.Map[String, String]()
  private val pathCache = mutable.Map[String, String]()
  private val configCache = mutable.Map[String, String]()

  def registerMetadata(sourceId: String, metadata: String): Unit = {
    sourceMetadata(sourceId) = metadata
  }

  def getMetadata(sourceId: String): Option[String] = {
    sourceMetadata.get(sourceId)
  }

  def cachePath(sourceId: String, path: String): Unit = {
    pathCache(sourceId) = path
  }

  def getCachedPath(sourceId: String): Option[String] = {
    pathCache.get(sourceId)
  }

  def cacheConfig(sourceId: String, config: String): Unit = {
    configCache(sourceId) = config
  }

  def getCachedConfig(sourceId: String): Option[String] = {
    configCache.get(sourceId)
  }

  def getAllSourceIds: List[String] = {
    (sourceMetadata.keys ++ pathCache.keys ++ configCache.keys).toList.distinct
  }
}
