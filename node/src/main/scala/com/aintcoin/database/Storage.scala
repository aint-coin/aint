package com.aintcoin.database

import com.aintcoin.block.Block
import com.aintcoin.common.state.ByteStr
import com.aintcoin.state.{GeneratorSet, Height, StateSnapshot}
import com.aintcoin.transaction.DiscardedBlocks

trait Storage {
  def append(
      snapshot: StateSnapshot,
      carryFee: Long,
      totalFee: Long,
      reward: Option[Long],
      hitSource: ByteStr,
      computedBlockStateHash: ByteStr,
      block: Block,
      newFinalizedHeight: Height,
      generatorSet: GeneratorSet
  ): Unit
  def lastBlock: Option[Block]
  def rollbackTo(height: Height): Either[String, DiscardedBlocks]
  def safeRollbackHeight: Height
}
