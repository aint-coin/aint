package com.aintcoin.utx

import com.aintcoin.common.state.ByteStr
import com.aintcoin.state.StateSnapshot
import com.aintcoin.transaction.Transaction

final class UtxPriorityPool {

  @volatile private var priorityTxIds = Seq.empty[ByteStr]

  def priorityTransactionIds: Seq[ByteStr] = priorityTxIds

  private[utx] def setPriorityDiffs(discDiffs: Seq[StateSnapshot]): Set[Transaction] = {
    priorityTxIds = discDiffs.flatMap(_.transactions.keys)
    discDiffs.flatMap(_.transactions.values.map(_.transaction)).toSet
  }
}
