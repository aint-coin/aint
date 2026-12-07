package com.aintcoin.transaction.validation.impl

import com.aintcoin.transaction.assets.ReissueTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}

object ReissueTxValidator extends TxValidator[ReissueTransaction] {
  override def validate(tx: ReissueTransaction): ValidatedV[ReissueTransaction] = V.seq(tx)()
}
