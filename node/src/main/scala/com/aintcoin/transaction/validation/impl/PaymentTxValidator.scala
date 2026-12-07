package com.aintcoin.transaction.validation.impl

import cats.data.ValidatedNel
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.PaymentTransaction
import com.aintcoin.transaction.validation.TxValidator

object PaymentTxValidator extends TxValidator[PaymentTransaction] {
  override def validate(transaction: PaymentTransaction): ValidatedNel[ValidationError, PaymentTransaction] = {
    import transaction.*
    V.seq(transaction)(
      V.noOverflow(fee.value, amount.value),
      V.addressChainId(recipient, chainId)
    )
  }
}
