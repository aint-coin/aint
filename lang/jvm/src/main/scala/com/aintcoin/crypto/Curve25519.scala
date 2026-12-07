package com.aintcoin.crypto

// Historical name kept so existing import sites compile unchanged; the scheme is now FIPS 204 ML-DSA (see MLDsa).
object Curve25519 {
  val KeyLength: Int       = MLDsa.KeyLength
  val SignatureLength: Int = MLDsa.SignatureLength
  val SeedLength: Int      = MLDsa.SeedLength

  def privateKeyFromSeed(seed: Array[Byte]): Array[Byte]            = MLDsa.privateKeyFromSeed(seed)
  def publicKeyFromPrivateKey(privateKey: Array[Byte]): Array[Byte] = MLDsa.publicKeyFromPrivateKey(privateKey)

  def createKeyPair(seed: Array[Byte]): (Array[Byte], Array[Byte]) = MLDsa.createKeyPair(seed)

  def sign(privateKey: Array[Byte], message: Array[Byte]): Array[Byte] = MLDsa.sign(privateKey, message)

  def verify(signature: Array[Byte], message: Array[Byte], publicKey: Array[Byte]): Boolean =
    MLDsa.verify(signature, message, publicKey)
}
