package com.aintcoin.crypto

import com.aintcoin.test.PropSpec
import org.scalacheck.{Arbitrary, Gen}

import java.util.Arrays

class MLDsaTest extends PropSpec {

  private val seedGen: Gen[Array[Byte]] =
    Gen.containerOfN[Array, Byte](MLDsa.SeedLength, Arbitrary.arbByte.arbitrary)

  private val messageGen: Gen[Array[Byte]] =
    Gen.asciiPrintableStr.map(_.getBytes("UTF-8"))

  property("round-trips a valid signature") {
    forAll(seedGen, messageGen) { (seed, message) =>
      val (privateKey, publicKey) = MLDsa.createKeyPair(seed)
      MLDsa.verify(MLDsa.sign(privateKey, message), message, publicKey) shouldBe true
    }
  }

  property("rejects a tampered signature") {
    forAll(seedGen, messageGen) { (seed, message) =>
      val (privateKey, publicKey) = MLDsa.createKeyPair(seed)
      val signature               = MLDsa.sign(privateKey, message)
      val tampered                = signature.clone()
      tampered(0) = (tampered(0) ^ 1).toByte
      MLDsa.verify(tampered, message, publicKey) shouldBe false
    }
  }

  property("rejects a signature under a different public key") {
    forAll(seedGen, seedGen, messageGen) { (seedA, seedB, message) =>
      whenever(!Arrays.equals(seedA, seedB)) {
        val (privateKeyA, _) = MLDsa.createKeyPair(seedA)
        val (_, publicKeyB)  = MLDsa.createKeyPair(seedB)
        MLDsa.verify(MLDsa.sign(privateKeyA, message), message, publicKeyB) shouldBe false
      }
    }
  }

  property("derives the same key pair from the same seed") {
    forAll(seedGen) { seed =>
      val (privateKey1, publicKey1) = MLDsa.createKeyPair(seed)
      val (privateKey2, publicKey2) = MLDsa.createKeyPair(seed)
      Arrays.equals(privateKey1, privateKey2) shouldBe true
      Arrays.equals(publicKey1, publicKey2) shouldBe true
    }
  }

  property("signs deterministically") {
    forAll(seedGen, messageGen) { (seed, message) =>
      val (privateKey, _) = MLDsa.createKeyPair(seed)
      Arrays.equals(MLDsa.sign(privateKey, message), MLDsa.sign(privateKey, message)) shouldBe true
    }
  }

  property("rejects a public key of the wrong length") {
    forAll(seedGen, messageGen) { (seed, message) =>
      val (privateKey, _) = MLDsa.createKeyPair(seed)
      val signature       = MLDsa.sign(privateKey, message)
      MLDsa.verify(signature, message, Array[Byte](1, 2, 3)) shouldBe false
    }
  }
}
