package com.aintcoin.api.common

import com.aintcoin.state.{Height, InvokeScriptResult, TxMeta}
import com.aintcoin.transaction.Transaction
import com.aintcoin.transaction.smart.InvokeTransaction

sealed trait TransactionMeta {
  def height: Height
  def transaction: Transaction
  def status: TxMeta.Status
  def spentComplexity: Long
}

object TransactionMeta {

  def unapply(tm: TransactionMeta): Option[(Height, Transaction, TxMeta.Status)] =
    Some((tm.height, tm.transaction, tm.status))

  def create(
      height: Height,
      transaction: Transaction,
      status: TxMeta.Status,
      spentComplexity: Long,
      loadStateChanges: Transaction => Option[InvokeScriptResult]
  ): TransactionMeta =
    transaction match {
      case ist: InvokeTransaction =>
        Invoke(height, ist, status, spentComplexity, loadStateChanges(ist))

      case _ =>
        Default(height, transaction, status, spentComplexity)
    }

  sealed trait HasStateChanges { self: TransactionMeta =>
    def invokeScriptResult: Option[InvokeScriptResult]
  }

  final case class Default(height: Height, transaction: Transaction, status: TxMeta.Status, spentComplexity: Long) extends TransactionMeta

  final case class Invoke(
      height: Height,
      transaction: InvokeTransaction,
      status: TxMeta.Status,
      spentComplexity: Long,
      invokeScriptResult: Option[InvokeScriptResult]
  ) extends TransactionMeta
      with HasStateChanges
}
