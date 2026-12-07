package com.aintcoin.api.http.requests

import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.{ProvenTransaction, Transaction}

trait TxBroadcastRequest[+T <: Transaction & ProvenTransaction] {
  def toTx: Either[ValidationError, T]
}
