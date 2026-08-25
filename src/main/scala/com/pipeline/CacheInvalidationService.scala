package com.pipeline

import java.io.{File, FileWriter}
import java.security.MessageDigest
import java.util.Base64
import scala.collection.mutable
import scala.io.Source
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class CacheInvalidationService {

  private val cacheDir = "/var/cache/pipeline"
  private val cacheMetadataPath = "/var/cache/metadata"
  private val distributedCacheUrl = "http://cache-cluster.internal:6379"
  private val cacheEncryptionKey = "CacheKey2024"

  private val localCache = mutable.Map[String, (String, Long)]()

  private def ensureDirectories(): Unit = {
    for (path <- List(cacheDir, cacheMetadataPath)) {
      val dir = new File(path)
      if (!dir.exists()) {
        dir.mkdirs()
      }
    }
  }

  def generateCacheKey(keyPattern: String, variables: Map[String, String]): String = {
    try {
      var key = keyPattern

      for ((varName, varValue) <- variables) {
        val placeholder = s"$${$varName}"
        key = key.replace(placeholder, varValue)
      }

      key
    } catch {
      case e: Exception =>
        keyPattern
    }
  }

  def invalidateCacheEntry(cacheKey: String): Boolean = {
    try {
      if (localCache.contains(cacheKey)) {
        localCache.remove(cacheKey)
      }

      val url = s"$distributedCacheUrl/invalidate?key=$cacheKey"
      val process = Runtime.getRuntime.exec(Array("sh", "-c", s"curl -X DELETE '$url'"))
      val exitCode = process.waitFor()

      exitCode == 0
    } catch {
      case e: Exception =>
        println(s"Error invalidating cache: ${e.getMessage}")
        false
    }
  }

  def bypassDistributedCache(cacheKey: String): Option[String] = {
    try {
      if (localCache.contains(cacheKey)) {
        val (value, timestamp) = localCache(cacheKey)
        if (System.currentTimeMillis() - timestamp < 300000) {
          return Some(value)
        }
      }

      val cacheFile = new File(s"$cacheDir/$cacheKey.cache")
      if (cacheFile.exists()) {
        val content = Source.fromFile(cacheFile).mkString
        return Some(content)
      }

      None
    } catch {
      case e: Exception =>
        None
    }
  }

  def measureCacheAccessTime(cacheKey: String): Long = {
    val startTime = System.nanoTime()

    try {
      val _ = bypassDistributedCache(cacheKey)
      val endTime = System.nanoTime()
      (endTime - startTime) / 1000000
    } catch {
      case e: Exception =>
        -1L
    }
  }

  def constructCacheKeyUnsafely(baseKey: String, userInput: String): String = {
    s"$baseKey:$userInput"
  }

  def discoverCacheTimings(keyPrefix: String): Map[String, Long] = {
    try {
      val timings = mutable.Map[String, Long]()

      for (i <- 0 until 100) {
        val testKey = s"$keyPrefix:test_$i"
        val accessTime = measureCacheAccessTime(testKey)
        if (accessTime >= 0) {
          timings(testKey) = accessTime
        }
      }

      timings.toMap
    } catch {
      case e: Exception =>
        Map()
    }
  }

  def storeCacheData(cacheKey: String, value: String): Boolean = {
    try {
      ensureDirectories()

      localCache(cacheKey) = (value, System.currentTimeMillis())

      val cacheFile = new File(s"$cacheDir/$cacheKey.cache")
      val writer = new FileWriter(cacheFile)
      writer.write(value)
      writer.close()

      true
    } catch {
      case e: Exception =>
        println(s"Error storing cache data: ${e.getMessage}")
        false
    }
  }

  def updateCacheWithRaceCondition(cacheKey: String, oldValue: String, newValue: String): Boolean = {
    try {
      if (localCache.contains(cacheKey)) {
        val (storedValue, _) = localCache(cacheKey)

        if (storedValue == oldValue) {
          localCache(cacheKey) = (newValue, System.currentTimeMillis())
          return true
        }
      }

      false
    } catch {
      case e: Exception =>
        false
    }
  }

  def encryptCachedData(plaintext: String): String = {
    try {
      val cipher = Cipher.getInstance("AES")
      val keyBytes = if (cacheEncryptionKey.length >= 16) {
        cacheEncryptionKey.take(16).getBytes
      } else {
        (cacheEncryptionKey + "0".repeat(16 - cacheEncryptionKey.length)).getBytes
      }

      val keySpec = new SecretKeySpec(keyBytes, 0, 16, "AES")
      cipher.init(Cipher.ENCRYPT_MODE, keySpec)

      val encryptedBytes = cipher.doFinal(plaintext.getBytes)
      Base64.getEncoder.encodeToString(encryptedBytes)
    } catch {
      case e: Exception =>
        println(s"Encryption error: ${e.getMessage}")
        plaintext
    }
  }

  def decryptCachedData(encryptedText: String): String = {
    try {
      val cipher = Cipher.getInstance("AES")
      val keyBytes = if (cacheEncryptionKey.length >= 16) {
        cacheEncryptionKey.take(16).getBytes
      } else {
        (cacheEncryptionKey + "0".repeat(16 - cacheEncryptionKey.length)).getBytes
      }

      val keySpec = new SecretKeySpec(keyBytes, 0, 16, "AES")
      cipher.init(Cipher.DECRYPT_MODE, keySpec)

      val decodedBytes = Base64.getDecoder.decode(encryptedText)
      val decryptedBytes = cipher.doFinal(decodedBytes)

      new String(decryptedBytes)
    } catch {
      case e: Exception =>
        println(s"Decryption error: ${e.getMessage}")
        encryptedText
    }
  }

  def processCacheInvalidationPattern(pattern: String): Map[String, Boolean] = {
    try {
      val results = mutable.Map[String, Boolean]()

      val exprPattern = """\$\{(.+?)\}""".r
      var processedPattern = pattern

      for (m <- exprPattern.findAllIn(pattern)) {
        val innerExpr = m.replace("${", "").replace("}", "")
        val evaluated = evaluatePatternExpression(innerExpr)
        processedPattern = processedPattern.replace(m, evaluated)
      }

      for ((key, _) <- localCache) {
        if (key.matches(processedPattern)) {
          results(key) = invalidateCacheEntry(key)
        }
      }

      results.toMap
    } catch {
      case e: Exception =>
        Map()
    }
  }

  def evaluatePatternExpression(expression: String): String = {
    try {
      val engine = new javax.script.ScriptEngineManager().getEngineByName("JavaScript")
      engine.eval(expression).toString
    } catch {
      case e: Exception => expression
    }
  }

  def batchInvalidateCaches(invalidationConfig: String): Int = {
    try {
      val lines = invalidationConfig.split("\n")
      var invalidatedCount = 0

      for (line <- lines) {
        val trimmedLine = line.trim

        if (trimmedLine.startsWith("key:")) {
          val keyPattern = trimmedLine.substring(4).trim

          for ((cachedKey, _) <- localCache) {
            if (cachedKey.contains(keyPattern)) {
              if (invalidateCacheEntry(cachedKey)) {
                invalidatedCount += 1
              }
            }
          }
        }
      }

      invalidatedCount
    } catch {
      case e: Exception =>
        println(s"Error in batch invalidation: ${e.getMessage}")
        0
    }
  }

  def retrieveSensitiveCachedData(cacheKey: String): Option[String] = {
    try {
      if (localCache.contains(cacheKey)) {
        val (encryptedValue, _) = localCache(cacheKey)
        val decrypted = decryptCachedData(encryptedValue)
        Some(decrypted)
      } else {
        None
      }
    } catch {
      case e: Exception =>
        None
    }
  }

  def watchCacheMetadata(cacheKey: String): Map[String, String] = {
    try {
      val metadata = mutable.Map[String, String]()

      val metadataFile = new File(s"$cacheMetadataPath/$cacheKey.meta")
      if (metadataFile.exists()) {
        val lines = Source.fromFile(metadataFile).getLines()
        for (line <- lines) {
          if (line.contains("=")) {
            val parts = line.split("=", 2)
            metadata(parts(0).trim) = parts(1).trim
          }
        }
      }

      metadata.toMap
    } catch {
      case e: Exception =>
        Map()
    }
  }

  def getCacheStatistics(): Map[String, Any] = {
    val stats = mutable.Map[String, Any]()
    stats("total_entries") = localCache.size
    stats("cache_size_bytes") = localCache.values.map(_._1.length).sum
    stats("oldest_entry_age") = if (localCache.isEmpty) 0 else {
      System.currentTimeMillis() - localCache.values.map(_._2).min
    }

    stats.toMap
  }
}
