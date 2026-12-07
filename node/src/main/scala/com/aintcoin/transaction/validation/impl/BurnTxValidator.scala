package com.aintcoin.transaction.validation.impl

import cats.syntax.validated.*
import com.aintcoin.transaction.assets.BurnTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}

object BurnTxValidator extends TxValidator[BurnTransaction] {
  override def validate(tx: BurnTransaction): ValidatedV[BurnTransaction] = tx.validNel
}
