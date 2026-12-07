package com.aintcoin
import com.aintcoin.block.Block
import com.aintcoin.lang.ValidationError
import com.aintcoin.state.BlockchainUpdaterImpl.BlockApplyResult
import com.aintcoin.state.{Blockchain, StateSnapshot}
import com.aintcoin.transaction.Transaction

package object mining {
  private[mining] def createConstConstraint(maxSize: Long, transactionSize: => Long, description: String) = OneDimensionalMiningConstraint(
    maxSize,
    new com.aintcoin.mining.TxEstimators.Fn {
      override def apply(b: Blockchain, t: Transaction, s: StateSnapshot): Long = transactionSize
      override val minEstimate                                                  = transactionSize
      override val toString: String                                             = s"const($transactionSize)"
    },
    description
  )

  type Appender = Block => Either[ValidationError, BlockApplyResult]
}
