package com.aintcoin.events

import com.aintcoin.lang.ValidationError
import com.aintcoin.state.StateSnapshot
import com.aintcoin.transaction.Transaction

sealed trait UtxEvent
object UtxEvent {
  final case class TxAdded(tx: Transaction, snapshot: StateSnapshot) extends UtxEvent {
    override def toString: String = s"TxAdded(${tx.id()})"
  }
  final case class TxRemoved(tx: Transaction, reason: Option[ValidationError]) extends UtxEvent {
    override def toString: String = s"TxRemoved(${tx.id()})"
  }
}
