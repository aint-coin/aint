package com.aintcoin.transaction.validation.impl

import cats.data.Validated.Valid
import com.aintcoin.transaction.CommitToGenerationTransaction
import com.aintcoin.transaction.validation.*

object CommitToGenerationTxValidator extends TxValidator[CommitToGenerationTransaction] {
  override def validate(tx: CommitToGenerationTransaction): ValidatedV[CommitToGenerationTransaction] =
    Valid(tx) // Nothing to validate
}
