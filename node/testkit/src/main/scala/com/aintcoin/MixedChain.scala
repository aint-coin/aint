package com.aintcoin

import com.aintcoin.block.Block
import com.aintcoin.db.WithDomain
import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.features.BlockchainFeatures
import com.aintcoin.history.Domain
import com.aintcoin.settings.AintSettings
import com.aintcoin.test.DomainPresets
import com.aintcoin.test.DomainPresets.AintSettingsOps
import com.aintcoin.transaction.Asset.Waves
import com.aintcoin.transaction.{TxHelpers, TxVersion}

/** A chain for export/import tests: legacy blocks first, then protobuf blocks holding legacy-bytes, protobuf and Ethereum transactions, plus
  * empty blocks.
  */
trait MixedChain { self: WithDomain =>
  private val ProtoBlocksFrom = 4

  val mixedChainSettings: AintSettings = DomainPresets.RideV6.setFeaturesHeight(
    BlockchainFeatures.BlockV5          -> ProtoBlocksFrom,
    BlockchainFeatures.SynchronousCalls -> ProtoBlocksFrom,
    BlockchainFeatures.RideV6           -> ProtoBlocksFrom,
    BlockchainFeatures.BlockReward      -> ProtoBlocksFrom
  )

  def withMixedChain[A](f: Domain => A): A =
    withDomain(
      mixedChainSettings,
      Seq(AddrWithBalance(TxHelpers.defaultAddress), AddrWithBalance(TxHelpers.secondAddress))
    ) { d =>
      d.appendBlock(Block.NgBlockVersion, TxHelpers.transfer(version = TxVersion.V1), TxHelpers.transfer(version = TxVersion.V2))
      d.appendBlock(Block.NgBlockVersion, TxHelpers.transfer(version = TxVersion.V2))
      d.appendBlock(
        Block.ProtoBlockVersion,
        TxHelpers.transfer(version = TxVersion.V2),
        TxHelpers.transfer(version = TxVersion.V3)
      )
      d.appendBlock(Block.ProtoBlockVersion)
      d.appendBlock(Block.ProtoBlockVersion, TxHelpers.transfer(version = TxVersion.V3))
      d.appendBlock(Block.ProtoBlockVersion)
      f(d)
    }
}
