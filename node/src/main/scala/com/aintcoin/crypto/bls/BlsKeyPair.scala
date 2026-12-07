package com.aintcoin.crypto.bls

import com.aintcoin.account.PrivateKey as WavesPrivateKey
import com.aintcoin.common.state.ByteStr

import java.util

sealed trait BlsKeyPair {
  def publicKey: BlsPublicKey

  def sign(message: Array[Byte]): BlsSignature
}

object BlsKeyPair {
  def apply(wavesPrivateKey: WavesPrivateKey): BlsKeyPair = new BlsSeedKeyPair(wavesPrivateKey.arr)
}

private final class BlsSeedKeyPair(private val wavesPrivateKey: Array[Byte]) extends BlsKeyPair {
  private lazy val sk: Array[Byte] = BlsUtils.mkSecretKey(wavesPrivateKey)
  lazy val publicKey: BlsPublicKey = BlsPublicKey.unchecked(ByteStr(BlsUtils.mkPublicKey(sk)))

  def sign(message: Array[Byte]): BlsSignature = BlsSignature.unsafe(ByteStr(BlsUtils.signBasic(sk, message)))

  override def equals(other: Any): Boolean = other match {
    case other: BlsSeedKeyPair => util.Arrays.equals(other.wavesPrivateKey, wavesPrivateKey)
    case _                     => false
  }

  private lazy val hc          = util.Arrays.hashCode(wavesPrivateKey)
  override def hashCode(): Int = hc
}
