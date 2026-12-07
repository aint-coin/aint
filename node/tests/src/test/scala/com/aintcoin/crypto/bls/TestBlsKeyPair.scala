package com.aintcoin.crypto.bls

object TestBlsKeyPair {
  def unsafe(wavesPrivateKey: Array[Byte]): BlsKeyPair = new BlsSeedKeyPair(wavesPrivateKey)
}
