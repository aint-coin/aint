package com.aintcoin.state.diffs

import cats.syntax.either.*
import com.aintcoin.lang.ValidationError
import com.aintcoin.state.*
import com.aintcoin.transaction.DataTransaction
import com.aintcoin.transaction.validation.impl.DataTxValidator

object DataTransactionDiff {
  def apply(blockchain: Blockchain)(tx: DataTransaction): Either[ValidationError, StateSnapshot] = {
    val sender = tx.sender.toAddress
    for {
      // Validate data size
      _ <- DataTxValidator.payloadSizeValidation(blockchain, tx).toEither.leftMap(_.head)
      snapshot <- StateSnapshot.build(
        blockchain,
        portfolios = Map(sender -> Portfolio(-tx.fee.value)),
        accountData = Map(sender -> tx.data.map(item => item.key -> item).toMap)
      )
    } yield snapshot
  }
}
