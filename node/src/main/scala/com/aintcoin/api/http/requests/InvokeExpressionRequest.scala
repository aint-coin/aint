package com.aintcoin.api.http.requests

import com.aintcoin.account.PublicKey
import com.aintcoin.lang.ValidationError
import com.aintcoin.lang.script.Script
import com.aintcoin.lang.script.v1.ExprScript
import com.aintcoin.transaction.Proofs
import com.aintcoin.transaction.TxValidationError.GenericError
import com.aintcoin.transaction.smart.InvokeExpressionTransaction
import play.api.libs.json.*

case class InvokeExpressionRequest(
    version: Option[Byte],
    senderPublicKey: String,
    fee: Long,
    feeAssetId: Option[String],
    expression: String,
    timestamp: Long,
    proofs: Proofs
) extends TxBroadcastRequest[InvokeExpressionTransaction] {
  def toTx: Either[ValidationError, InvokeExpressionTransaction] =
    for {
      _sender     <- PublicKey.fromBase58String(senderPublicKey)
      _feeAssetId <- parseBase58ToAsset(feeAssetId.filter(_.nonEmpty), "Invalid feeAssetId")
      _expression <- Script.fromBase64String(expression).flatMap {
        case script: ExprScript => Right(script)
        case _                  => Left(GenericError("Unexpected expression type for InvokeExpression"))
      }
      t <- InvokeExpressionTransaction.create(
        version.getOrElse(1.toByte),
        _sender,
        _expression,
        fee,
        _feeAssetId,
        timestamp,
        proofs
      )
    } yield t
}

object InvokeExpressionRequest {
  given Reads[InvokeExpressionRequest] = Json.reads
}
