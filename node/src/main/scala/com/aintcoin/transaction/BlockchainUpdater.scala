package com.aintcoin.transaction

import com.aintcoin.block.Block.BlockId
import com.aintcoin.block.{Block, BlockSnapshot, MicroBlock, MicroBlockSnapshot}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.ValidationError
import com.aintcoin.state.BlockchainUpdaterImpl.BlockApplyResult
import com.aintcoin.state.{Blockchain, GeneratorSet, Height}
import monix.reactive.Observable

trait BlockchainUpdater {
  def processBlock(
      block: Block,
      hitSource: ByteStr,
      snapshot: Option[BlockSnapshot],
      generatorSet: GeneratorSet,
      challengedHitSource: Option[ByteStr] = None,
      verify: Boolean = true,
      txSignParCheck: Boolean = true
  ): Either[ValidationError, BlockApplyResult]
  def processMicroBlock(microBlock: MicroBlock, snapshot: Option[MicroBlockSnapshot], verify: Boolean = true): Either[ValidationError, BlockId]
  def computeNextReward: Option[Long]
  def removeAfter(blockId: ByteStr): Either[ValidationError, DiscardedBlocks]

  /** The lowest height block sync may fork from: the finalized height, or `max-rollback` below the tip while finality lags behind that. Sync
    * advertises ids down to it and rejects forks below it; removeAfter is not bound by it.
    */
  def syncBoundary: Height

  /** Ids from the tip down to [[syncBoundary]], the anchors a block id request offers. */
  def lastBlockIds: Seq[ByteStr]
  def lastBlockInfo: Observable[LastBlockInfo]

  /** Transactions of the block with this id, with the microblock transactions merged in when it is the liquid tip. */
  def blockTxsAt(id: BlockId): Seq[Transaction]
  def isLastBlockId(id: ByteStr): Boolean
  def referencedBlockchain(reference: ByteStr): Blockchain
  def shutdown(): Unit
}

case class LastBlockInfo(id: BlockId, height: Height, score: BigInt, finalizedHeight: Height, ready: Boolean)
