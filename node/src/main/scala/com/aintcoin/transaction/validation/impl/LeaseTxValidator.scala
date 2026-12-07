package com.aintcoin.transaction.validation.impl

import cats.data.ValidatedNel
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.lease.LeaseTransaction
import com.aintcoin.transaction.validation.TxValidator
import com.aintcoin.transaction.{TxPositiveAmount, TxValidationError}

object LeaseTxValidator extends TxValidator[LeaseTransaction] {
  override def validate(tx: LeaseTransaction): ValidatedNel[ValidationError, LeaseTransaction] = {
    import tx.*
    V.seq(tx)(
      V.noOverflow(amount.value, fee.value),
      V.cond(sender.toAddress != recipient, TxValidationError.ToSelf),
      V.addressChainId(recipient, chainId)
    )
  }

  def validateAmount(amount: Long): Either[ValidationError, TxPositiveAmount] =
    TxPositiveAmount.from(amount).left.map[ValidationError](_ => TxValidationError.NonPositiveAmount(amount, "waves"))
}
