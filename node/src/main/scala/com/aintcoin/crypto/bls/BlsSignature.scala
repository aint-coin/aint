package com.aintcoin.crypto.bls

import com.aintcoin.common.state.ByteStr
import com.aintcoin.transaction.TxValidationError.GenericError

opaque type BlsSignature = ByteStr

object BlsSignature {
  val SizeInBytes = BlsUtils.SignatureSizeInBytes

  extension (self: BlsSignature) {
    def byteStr: ByteStr = self
    def arr: Array[Byte] = byteStr.arr
    def base58: String   = byteStr.toString

    def verifyBasic(message: Array[Byte], blsPk: BlsPublicKey): Either[String, Unit] =
      BlsUtils.verifyBasic(byteStr.arr, message, blsPk.arr)
  }

  private[bls] def unsafe(byteStr: ByteStr): BlsSignature = apply(byteStr) match {
    case Left(e)  => throw new IllegalArgumentException(e.err)
    case Right(r) => r
  }

  def apply(arr: Array[Byte]): Either[GenericError, BlsSignature] = apply(ByteStr(arr))
  def apply(byteStr: ByteStr): Either[GenericError, BlsSignature] = BlsUtils.sanityCheckSignature(byteStr.arr) match {
    case Right(_)  => Right(byteStr)
    case Left(err) => Left(GenericError(err))
  }
}
