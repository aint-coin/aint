package com.aintcoin

import com.aintcoin.account.{PrivateKey, PublicKey}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.TxValidationError.GenericError
import com.aintcoin.utils.*

import scala.annotation.unused

package object crypto {
  // Constants. MLDsa (FIPS 204 ML-DSA-87) replaces Curve25519 as the account signature scheme.
  val SignatureLength: Int   = MLDsa.SignatureLength // 4627
  val KeyLength: Int         = MLDsa.KeyLength       // 2592, public key
  val SeedLength: Int        = MLDsa.SeedLength      // 32, private key seed
  val DigestLength: Int      = 32

  // Digests
  def fastHash(m: Array[Byte]): Array[Byte]   = Blake2b256.hash(m)
  def fastHash(s: String): Array[Byte]        = fastHash(s.utf8Bytes)
  def secureHash(m: Array[Byte]): Array[Byte] = Keccak256.hash(Blake2b256.hash(m))
  def secureHash(s: String): Array[Byte]      = secureHash(s.utf8Bytes)

  // Signatures
  def sign(account: PrivateKey, message: Array[Byte]): ByteStr =
    ByteStr(MLDsa.sign(account.arr, message))

  def verify(signature: ByteStr, message: Array[Byte], publicKey: PublicKey, @unused checkWeakPk: Boolean = false): Boolean =
    MLDsa.verify(signature.arr, message, publicKey.arr)

  // Signature-based VRF over ML-DSA: the proof is an ML-DSA signature, the output is its secure hash.
  def signVRF(account: PrivateKey, message: Array[Byte]): ByteStr =
    ByteStr(MLDsa.sign(account.arr, message))

  def verifyVRF(
      signature: ByteStr,
      message: Array[Byte],
      publicKey: PublicKey,
      @unused checkWeakPk: Boolean = false
  ): Either[ValidationError, ByteStr] =
    if (MLDsa.verify(signature.arr, message, publicKey.arr)) Right(ByteStr(secureHash(signature.arr)))
    else Left(GenericError("Could not verify VRF proof"))

  // ML-DSA has no weak public keys, so this is always false.
  def isWeakPublicKey(publicKey: Array[Byte]): Boolean = false
}
