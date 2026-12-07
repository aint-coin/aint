package com.aintcoin.transaction.validation.impl

import cats.syntax.either.*
import com.aintcoin.lang.v1.ContractLimits
import com.aintcoin.transaction.TxValidationError.GenericError
import com.aintcoin.transaction.smart.InvokeExpressionTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}

object InvokeExpressionTxValidator extends TxValidator[InvokeExpressionTransaction] {
  override def validate(tx: InvokeExpressionTransaction): ValidatedV[InvokeExpressionTransaction] = {
    val size  = tx.expressionBytes.size
    val limit = ContractLimits.MaxContractSizeInBytes
    V.seq(tx)(
      Either
        .cond(
          size <= limit,
          (),
          GenericError(s"InvokeExpressionTransaction bytes length = $size exceeds limit = $limit")
        )
        .toValidatedNel
    )
  }
}
