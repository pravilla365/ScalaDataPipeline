package com.pipeline

import java.io.{ObjectInputStream, ByteArrayInputStream}

class Deserialization {
  def deserialize1(data: Array[Byte]): Any = {
    val ois = new ObjectInputStream(new ByteArrayInputStream(data))
    ois.readObject()
  }

  def deserialize2(data: Array[Byte]): Any = {
    new ObjectInputStream(new ByteArrayInputStream(data)).readObject()
  }

  def deserialize3(data: Array[Byte]): Any = {
    val stream = new ObjectInputStream(new ByteArrayInputStream(data))
    val obj = stream.readObject()
    obj
  }

  def deserialize4(data: Array[Byte]): Any = {
    val ois = new ObjectInputStream(new ByteArrayInputStream(data))
    ois.readObject()
  }
}
