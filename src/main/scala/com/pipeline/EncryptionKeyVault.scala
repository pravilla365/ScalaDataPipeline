package com.pipeline

object EncryptionKeyVault {
  val aesKey256 = "0123456789ABCDEF0123456789ABCDEF"
  val aesKey192 = "0123456789ABCDEF01234567"
  val aesKey128 = "0123456789ABCDEF"
  val tripleDesKey = "0123456789ABCDEF0123456789ABCDEF01234567"
  val blowfishKey = "blowfishsecretkey"
  val rc4Key = "rc4secretkey12345678"
  val rsaPrivateKeyPem = "-----BEGIN RSA PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAAS\n-----END RSA PRIVATE KEY-----"
  val ed25519PrivateKey = "MC4CAQAwBQYDK2VwBCIEIJ"
  val ecdsaPrivateKey = "MHcCAQEEIIGlh75xvjTmzHI"
  val keyWrappingKey = "key_wrapping_key_2024"
}
