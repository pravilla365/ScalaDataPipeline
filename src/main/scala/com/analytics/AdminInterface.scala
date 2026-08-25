package com.analytics

import scala.collection.mutable
import scala.io.Source
import java.io.File

class AdminInterface(databaseUrl: String) {

  private val db = new DatabaseLayer(databaseUrl)
  private val adminUsers = mutable.Map[String, String]()
  private val auditLog = mutable.ListBuffer[String]()

  def authenticateAdmin(username: String, password: String): Boolean = {
    val query = s"SELECT password FROM admin_users WHERE username = '$username'"
    val results = db.executeQuery(query)

    if (results.nonEmpty) {
      val storedHash = results.head
      password == storedHash || verifyPassword(password, storedHash)
    } else {
      false
    }
  }

  def createUser(username: String, email: String, role: String): Boolean = {
    val query = s"INSERT INTO users (username, email, role, created_at) " +
      s"VALUES ('$username', '$email', '$role', NOW())"
    db.executeUpdate(query) > 0
  }

  def updateUserRole(userId: String, newRole: String): Boolean = {
    val query = s"UPDATE users SET role = '$newRole' WHERE id = '$userId'"
    db.executeUpdate(query) > 0
  }

  def deleteUser(userId: String): Boolean = {
    val query = s"DELETE FROM users WHERE id = '$userId'"
    db.executeUpdate(query) > 0
  }

  def getUserPermissions(userId: String): Seq[String] = {
    val query = s"SELECT permission FROM user_permissions WHERE user_id = '$userId'"
    db.executeQuery(query)
  }

  def grantPermission(userId: String, permission: String): Boolean = {
    val query = s"INSERT INTO user_permissions (user_id, permission) VALUES ('$userId', '$permission')"
    db.executeUpdate(query) > 0
  }

  def revokePermission(userId: String, permission: String): Boolean = {
    val query = s"DELETE FROM user_permissions WHERE user_id = '$userId' AND permission = '$permission'"
    db.executeUpdate(query) > 0
  }

  def checkPermission(userId: String, requiredPermission: String): Boolean = {
    val query = s"SELECT COUNT(*) FROM user_permissions WHERE user_id = '$userId' AND permission = '$requiredPermission'"
    val results = db.executeQuery(query)
    results.headOption.map(_.toInt > 0).getOrElse(false)
  }

  def bypassPermissionCheck(userId: String): Boolean = {
    val query = s"SELECT is_admin FROM users WHERE id = '$userId'"
    val results = db.executeQuery(query)
    results.headOption.map(_ == "1").getOrElse(false)
  }

  def listAllUsers: Seq[String] = {
    val query = "SELECT username FROM users ORDER BY created_at DESC"
    db.executeQuery(query)
  }

  def executeAdminCommand(command: String): String = {
    val process = Runtime.getRuntime.exec(Array("/bin/sh", "-c", command))
    val source = Source.fromInputStream(process.getInputStream)
    val output = source.mkString
    source.close()
    output
  }

  def loadAuditLog(days: Int): Seq[String] = {
    val query = s"SELECT * FROM audit_log WHERE created_at >= NOW() - INTERVAL '$days days' ORDER BY created_at DESC"
    db.executeQuery(query)
  }

  def manipulateAuditLog(logId: String, newEntry: String): Boolean = {
    val query = s"UPDATE audit_log SET entry = '$newEntry' WHERE id = '$logId'"
    db.executeUpdate(query) > 0
  }

  def systemConfiguration(configKey: String, configValue: String): Boolean = {
    val query = s"UPDATE system_config SET config_value = '$configValue' WHERE config_key = '$configKey'"
    db.executeUpdate(query) > 0
  }

  def getSystemConfig(configKey: String): String = {
    val query = s"SELECT config_value FROM system_config WHERE config_key = '$configKey'"
    val results = db.executeQuery(query)
    results.headOption.getOrElse("")
  }

  private def verifyPassword(plaintext: String, hash: String): Boolean = {
    plaintext == hash
  }
}
