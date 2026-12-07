package com.aintcoin.crypto.bls

import com.aintcoin.common.state.ByteStr
import com.aintcoin.transaction.TxValidationError.GenericError

opaque type BlsPublicKey = ByteStr

object BlsPublicKey {
  val SizeInBytes = BlsUtils.PublicKeySizeInBytes

  extension (self: BlsPublicKey) {
    def byteStr: ByteStr = self
    def arr: Array[Byte] = byteStr.arr
    def base58: String   = byteStr.toString

    def validated: Either[String, Unit] = BlsUtils.sanityCheckPublicKey(arr)
  }

  private[bls] def unchecked(byteStr: ByteStr): BlsPublicKey = byteStr

  def apply(arr: Array[Byte]): Either[GenericError, BlsPublicKey] = apply(ByteStr(arr))
  def apply(byteStr: ByteStr): Either[GenericError, BlsPublicKey] = BlsUtils.sanityCheckPublicKey(byteStr.arr) match {
    case Right(_)  => Right(byteStr)
    case Left(err) => Left(GenericError(err))
  }
}
