package com.aintcoin.api.http.requests

import com.aintcoin.account.{AddressScheme, PublicKey}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.Proofs
import com.aintcoin.transaction.lease.LeaseCancelTransaction
import play.api.libs.functional.syntax.*
import play.api.libs.json.*

case class LeaseCancelRequest(
    version: Option[Byte],
    senderPublicKey: String,
    leaseId: String,
    fee: Long,
    timestamp: Option[Long],
    signature: Option[ByteStr],
    proofs: Option[Proofs],
    chainId: Byte
) extends TxBroadcastRequest[LeaseCancelTransaction] {
  def toTx: Either[ValidationError, LeaseCancelTransaction] =
    for {
      validProofs  <- toProofs(signature, proofs)
      validLeaseId <- parseBase58(leaseId, "invalid.leaseTx", DigestStringLength)
      validSender  <- PublicKey.fromBase58String(senderPublicKey)
      tx <- LeaseCancelTransaction.create(
        version.getOrElse(1.toByte),
        validSender,
        validLeaseId,
        fee,
        timestamp.getOrElse(0L),
        validProofs
      )
    } yield tx
}

object LeaseCancelRequest {
  import com.aintcoin.utils.byteStrFormat
  given Format[LeaseCancelRequest] = Format(
    ((JsPath \ "version").readNullable[Byte] and
      (JsPath \ "senderPublicKey").read[String] and
      (JsPath \ "leaseId").read[String].orElse((JsPath \ "txId").read[String]) and
      (JsPath \ "fee").read[Long] and
      (JsPath \ "timestamp").readNullable[Long] and
      (JsPath \ "signature").readNullable[ByteStr] and
      (JsPath \ "proofs").readNullable[Proofs] and
      (JsPath \ "chainId").readWithDefault(AddressScheme.current.chainId))(LeaseCancelRequest.apply),
    Json.writes[LeaseCancelRequest]
  )
}
