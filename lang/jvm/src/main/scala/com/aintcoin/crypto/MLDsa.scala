package com.aintcoin.crypto

import org.bouncycastle.crypto.params.{MLDSAParameters, MLDSAPrivateKeyParameters, MLDSAPublicKeyParameters}
import org.bouncycastle.crypto.signers.MLDSASigner

// FIPS 204 ML-DSA (Dilithium) digital signatures. Quantum-resistant counterpart to Curve25519:
// a 32-byte seed expands deterministically into a key pair, and sign/verify mirror Curve25519's shape,
// so account key handling can switch schemes without changing its call sites.
object MLDsa {
  // NIST security category 5 (>= 256-bit quantum security). ml_dsa_44 / ml_dsa_65 trade smaller
  // keys and signatures for category 2 / 3; the sizes below change with the parameter set.
  private val Parameters = MLDSAParameters.ml_dsa_87

  val SeedLength: Int      = 32
  val KeyLength: Int       = 2592 // ML-DSA-87 public key, FIPS 204
  val SignatureLength: Int = 4627 // ML-DSA-87 signature, FIPS 204

  def privateKeyFromSeed(seed: Array[Byte]): Array[Byte] = Sha256.hash(seed)

  def publicKeyFromPrivateKey(privateKey: Array[Byte]): Array[Byte] = {
    require(privateKey.length == SeedLength, s"Invalid ML-DSA private key length: ${privateKey.length}")
    new MLDSAPrivateKeyParameters(Parameters, privateKey).getPublicKeyParameters.getEncoded
  }

  def createKeyPair(seed: Array[Byte]): (Array[Byte], Array[Byte]) = {
    val privateKey = privateKeyFromSeed(seed)
    privateKey -> publicKeyFromPrivateKey(privateKey)
  }

  def sign(privateKey: Array[Byte], message: Array[Byte]): Array[Byte] = {
    val signer = new MLDSASigner()
    signer.init(true, new MLDSAPrivateKeyParameters(Parameters, privateKey))
    signer.update(message, 0, message.length)
    signer.generateSignature()
  }

  def verify(signature: Array[Byte], message: Array[Byte], publicKey: Array[Byte]): Boolean =
    signature != null && signature.length == SignatureLength &&
      publicKey != null && publicKey.length == KeyLength &&
      message != null && {
        val verifier = new MLDSASigner()
        verifier.init(false, new MLDSAPublicKeyParameters(Parameters, publicKey))
        verifier.update(message, 0, message.length)
        verifier.verifySignature(signature)
      }
}
