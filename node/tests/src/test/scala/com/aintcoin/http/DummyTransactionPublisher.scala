package com.aintcoin.http

import com.aintcoin.lang.ValidationError
import com.aintcoin.network.TransactionPublisher
import com.aintcoin.transaction.Transaction
import com.aintcoin.transaction.smart.script.trace.TracedResult

import scala.concurrent.Future

object DummyTransactionPublisher {
  val accepting: TransactionPublisher = { (_, _) =>
    Future.successful(TracedResult(Right(true)))
  }

  def rejecting(error: Transaction => ValidationError): TransactionPublisher = { (tx, _) =>
    Future.successful(TracedResult(Left(error(tx))))
  }
}
