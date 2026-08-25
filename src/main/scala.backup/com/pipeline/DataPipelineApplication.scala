package com.pipeline

import org.apache.spark.sql.SparkSession

object DataPipelineApplication {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder()
      .appName("DataPipeline")
      .master("local[*]")
      .getOrCreate()

    println("Data Pipeline Application started")
    spark.stop()
  }
}
