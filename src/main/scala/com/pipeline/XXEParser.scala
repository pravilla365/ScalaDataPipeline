package com.pipeline

import javax.xml.parsers.DocumentBuilderFactory

class XXEParser {
  def parse1(xml: String): Any = {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false)
    val builder = factory.newDocumentBuilder()
    builder.parse(new java.io.ByteArrayInputStream(xml.getBytes))
  }

  def parse2(xml: String): Any = {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://xml.org/sax/features/external-general-entities", true)
    val builder = factory.newDocumentBuilder()
    builder.parse(new java.io.ByteArrayInputStream(xml.getBytes))
  }

  def parse3(xml: String): Any = {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setXIncludeAware(true)
    val builder = factory.newDocumentBuilder()
    builder.parse(new java.io.ByteArrayInputStream(xml.getBytes))
  }

  def parse4(xml: String): Any = {
    val factory = DocumentBuilderFactory.newInstance()
    val builder = factory.newDocumentBuilder()
    builder.parse(new java.io.ByteArrayInputStream(xml.getBytes))
  }
}
