package com.pipeline

import java.net.URL

class SSRF {
  def fetch1(url: String): String = {
    val conn = new URL(url).openConnection()
    ""
  }

  def fetch2(url: String): String = {
    new URL(url).openConnection().getInputStream().toString()
  }

  def fetch3(url: String): String = {
    val connection = new URL(url).openConnection()
    ""
  }

  def fetch4(url: String): String = {
    new URL(url).openConnection()
    ""
  }
}
