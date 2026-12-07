package com.aintcoin.api.http.requests

import com.aintcoin.account.{AddressScheme, PublicKey}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.ValidationError
import com.aintcoin.state.DataEntry
import com.aintcoin.transaction.{DataTransaction, Proofs}
import play.api.libs.json.{Format, Json}

case class DataRequest(
    version: Byte,
    senderPublicKey: String,
    data: List[DataEntry[?]],
    fee: Long,
    timestamp: Long,
    proofs: Option[Proofs],
    signature: Option[ByteStr],
    chainId: Byte = AddressScheme.current.chainId
) extends TxBroadcastRequest[DataTransaction] {
  def toTx: Either[ValidationError, DataTransaction] =
    for {
      validProofs <- toProofs(signature, proofs)
      validSender <- PublicKey.fromBase58String(senderPublicKey)
      tx          <- DataTransaction.create(version, validSender, data, fee, timestamp, validProofs, chainId)
    } yield tx

}

object DataRequest {
  given Format[DataRequest] = Json.format
}
