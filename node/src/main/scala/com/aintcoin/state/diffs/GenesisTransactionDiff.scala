package com.aintcoin.state.diffs

import com.aintcoin.lang.ValidationError
import com.aintcoin.state.{Blockchain, Portfolio, StateSnapshot}
import com.aintcoin.transaction.GenesisTransaction
import com.aintcoin.transaction.TxValidationError.GenericError

object GenesisTransactionDiff {
  def apply(b: Blockchain)(tx: GenesisTransaction): Either[ValidationError, StateSnapshot] = {
    if (b.height != 1)
      Left(GenericError(s"GenesisTransaction cannot appear in non-initial block (${b.height})"))
    else
      StateSnapshot.build(b, Map(tx.recipient -> Portfolio(balance = tx.amount.value)))
  }
}
