package com.aintcoin.mining.microblocks

import com.aintcoin.account.KeyPair
import com.aintcoin.block.Block
import com.aintcoin.mining.{MinerDebugInfo, MiningConstraint}
import com.aintcoin.settings.MinerSettings
import com.aintcoin.state.{Blockchain, EndorsementStorage}
import com.aintcoin.transaction.BlockchainUpdater
import com.aintcoin.utx.UtxPool
import io.netty.channel.group.ChannelGroup
import monix.eval.Task
import monix.execution.Scheduler
import monix.reactive.Observable

trait MicroBlockMiner {
  def generateMicroBlockSequence(
      account: KeyPair,
      accumulatedBlock: Block,
      restTotalConstraint: MiningConstraint,
      lastMicroBlock: Long
  ): Task[Unit]
}

object MicroBlockMiner {
  def apply(
      setDebugState: MinerDebugInfo.State => Unit,
      allChannels: ChannelGroup,
      blockchainUpdater: BlockchainUpdater & Blockchain,
      utx: UtxPool,
      endorsementStorage: EndorsementStorage,
      settings: MinerSettings,
      minerScheduler: Scheduler,
      appenderScheduler: Scheduler,
      transactionAdded: Observable[Unit]
  ): MicroBlockMiner =
    new MicroBlockMinerImpl(
      setDebugState,
      allChannels,
      blockchainUpdater,
      utx,
      endorsementStorage,
      settings,
      minerScheduler,
      appenderScheduler,
      transactionAdded
    )
}
