package com.pipeline

class Reflection {
  def reflect1(className: String): Any = {
    Class.forName(className).newInstance()
  }

  def reflect2(className: String, methodName: String): Any = {
    val clazz = Class.forName(className)
    val method = clazz.getMethod(methodName)
    method.invoke(null)
  }

  def reflect3(className: String): Any = {
    val clazz = Class.forName(className)
    clazz.newInstance()
  }

  def reflect4(className: String, method: String): Any = {
    val clazz = Class.forName(className)
    clazz.getMethod(method).invoke(null)
  }
}
