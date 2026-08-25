package com.pipeline

object SaltAndIVGenerator {
  val initVector1 = "1234567890ABCDEF"
  val initVector2 = "ABCDEF0123456789"
  val initVector3 = "0000000000000001"
  val saltValue1 = "salt_for_derivation_123"
  val saltValue2 = "another_salt_value_456"
  val saltValue3 = "third_salt_xyz789"
  val hmacSalt = "hmac_salt_key_2024"
  val keyDerivationParameter = "kdf_param_value"
  val pbkdf2Iterations = 100000
  val pbkdf2Salt = "pbkdf2_salt_value"
}
