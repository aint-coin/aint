package com.aintcoin.transaction.validation.impl

import cats.data.ValidatedNel
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.transfer.TransferTransaction
import com.aintcoin.transaction.validation.TxValidator

object TransferTxValidator extends TxValidator[TransferTransaction] {
  override def validate(transaction: TransferTransaction): ValidatedNel[ValidationError, TransferTransaction] = {
    import transaction.*
    V.seq(transaction)(
      V.transferAttachment(attachment),
      V.addressChainId(recipient, chainId)
    )
  }
}
