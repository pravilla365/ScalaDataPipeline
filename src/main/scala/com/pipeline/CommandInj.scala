package com.pipeline

class CommandInj {
  def exec1(cmd: String): String = {
    Runtime.getRuntime().exec(cmd)
    ""
  }

  def exec2(cmd: String): String = {
    val process = Runtime.getRuntime().exec(Array("bash", "-c", cmd))
    ""
  }

  def exec3(cmd: String): String = {
    Runtime.getRuntime().exec(cmd)
    ""
  }

  def exec4(cmd: String): String = {
    Runtime.getRuntime().exec(Array("sh", "-c", cmd))
    ""
  }
}
