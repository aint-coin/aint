package com.aintcoin.crypto.bls

import cats.syntax.either.*
import com.aintcoin.crypto.MLDsa

// BLS12-381 (supranational/blst) replaced with ML-DSA (FIPS 204, ML-DSA-87).
// ML-DSA does not support signature aggregation, so aggregate verification was
// removed in favor of verifying individual signatures.
private[bls] object BlsUtils {
  val PublicKeySizeInBytes = MLDsa.KeyLength
  val SignatureSizeInBytes = MLDsa.SignatureLength

  def mkSecretKey(seed: Array[Byte]): Array[Byte] = MLDsa.privateKeyFromSeed(seed)

  def mkPublicKey(sk: Array[Byte]): Array[Byte] = MLDsa.publicKeyFromPrivateKey(sk)

  def signBasic(sk: Array[Byte], message: Array[Byte]): Array[Byte] = MLDsa.sign(sk, message)

  def verifyBasic(sigBytes: Array[Byte], message: Array[Byte], pkBytes: Array[Byte]): Either[String, Unit] =
    Either.raiseUnless(MLDsa.verify(sigBytes, message, pkBytes))("Wrong ML-DSA signature")

  def sanityCheckPublicKey(bytes: Array[Byte]): Either[String, Unit] =
    Either.raiseUnless(bytes.length == PublicKeySizeInBytes) {
      s"Unexpected ML-DSA public key length: ${bytes.length}, expected $PublicKeySizeInBytes"
    }

  def sanityCheckSignature(bytes: Array[Byte]): Either[String, Unit] =
    Either.raiseUnless(bytes.length == SignatureSizeInBytes) {
      s"Unexpected ML-DSA signature length: ${bytes.length}, expected $SignatureSizeInBytes"
    }
}
