package com.aintcoin.account

import com.google.common.collect.Interners
import com.aintcoin.common.state.ByteStr
import com.aintcoin.common.utils.Base58
import com.aintcoin.crypto.*
import com.aintcoin.transaction.TxValidationError.InvalidAddress
import com.aintcoin.utils.base58Length
import play.api.libs.json.{Format, Writes}

opaque type PublicKey = ByteStr

object PublicKey {
  private val interner = Interners.newWeakInterner[PublicKey]()

  private val KeyStringLength: Int = base58Length(KeyLength)

  def isValidSize(length: Int): Boolean = length == KeyLength

  def apply(publicKey: ByteStr): PublicKey = {
    require(isValidSize(publicKey.size), s"invalid public key length: ${publicKey.arr.length}")
    interner.intern(publicKey)
  }

  def apply(publicKey: Array[Byte]): PublicKey =
    apply(ByteStr(publicKey))

  def fromBase58String(base58: String): Either[InvalidAddress, PublicKey] =
    (for {
      _     <- Either.cond(base58.length <= KeyStringLength, (), "Bad public key string length")
      bytes <- Base58.tryDecodeWithLimit(base58).toEither.left.map(ex => s"Unable to decode base58: ${ex.getMessage}")
    } yield PublicKey(bytes)).left.map(err => InvalidAddress(s"Invalid sender: $err"))

  def unapply(arg: Array[Byte]): Option[PublicKey] =
    Some(apply(arg))

  extension (pk: PublicKey) {
    def arr: Array[Byte]                  = pk.arr
    def byteStr: ByteStr                  = pk
    def toAddress: Address                = toAddress(AddressScheme.current.chainId)
    def toAddress(chainId: Byte): Address = Address.fromPublicKey(pk, chainId)
  }

  given Format[PublicKey] = Format[PublicKey](
    com.aintcoin.utils.byteStrFormat.map(this.apply),
    Writes(pk => com.aintcoin.utils.byteStrFormat.writes(pk))
  )
}
