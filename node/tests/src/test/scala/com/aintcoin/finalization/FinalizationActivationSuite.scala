package com.aintcoin.finalization

import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.features.BlockchainFeatures
import com.aintcoin.state.{GeneratorIndex, Height}
import com.aintcoin.test.DomainPresets.AintSettingsOps
import com.aintcoin.transaction.TxHelpers

class FinalizationActivationSuite extends BaseFinalizationSpec {
  private val node0Acc = TxHelpers.signer(0)
  private val node1Acc = TxHelpers.signer(1)

  private val defaultSettings = DomainPresets.DeterministicFinality
    .addFeatures(BlockchainFeatures.SmallerMinimalGeneratingBalance)
    .setFeaturesHeight(BlockchainFeatures.DeterministicFinality -> 5)
    .configure(_.copy(generationPeriodLength = 3))

  "activated at height 5, votes in block 9 finalize height 8 once the next block is appended" in withDomain(
    defaultSettings,
    AddrWithBalance.enoughBalances(node0Acc, node1Acc)
  ) { d =>
    val genesisBlockId = d.blockchain.lastBlockId.value
    (2 to 4).foreach(_ => d.appendBlock())

    log.debug("Append block 5 with commitments")
    d.appendBlock(Seq(node0Acc, node1Acc).map(x => TxHelpers.commitToGeneration(Height(9), x))*)
    (6 to 8).foreach(_ => d.appendBlock())

    log.debug("Append block 9 with votes")
    d.appender.appendBlock(
      d.createBlock(
        generator = node0Acc,
        strictTime = true,
        finalizationVoting = Some(
          mkFinalizationVoting(valid = Seq(GeneratorIndex(1)))
            .signed(endorsedId = d.lastBlockId, finalizedId = genesisBlockId, validEndorsers = node1Acc)
        )
      )
    )
    d.allFinalizedHeightIs(1)

    log.debug("Append block 10")
    d.appender.appendBlock(d.createBlock(generator = node1Acc, strictTime = true))
    d.allFinalizedHeightIs(8)
  }
}
