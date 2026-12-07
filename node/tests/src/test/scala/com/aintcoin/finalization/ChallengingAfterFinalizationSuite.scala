package com.aintcoin.finalization

import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto.DigestLength
import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.features.BlockchainFeatures
import com.aintcoin.history.Domain
import com.aintcoin.state.*
import com.aintcoin.test.DomainPresets.AintSettingsOps
import com.aintcoin.test.TestSchedulerOps
import com.aintcoin.transaction.TxHelpers
import com.aintcoin.wallet.Wallet
import org.scalatest.time.SpanSugar.convertLongToGrainOfTime

class ChallengingAfterFinalizationSuite extends BaseFinalizationSpec, TestSchedulerOps {
  private val thisNodeAcc        = Wallet.generateNewAccount(Domain.DefaultWalletSeed, nonce = 0)
  private val committedGenerator = TxHelpers.defaultSigner

  private val baseSettings = DomainPresets.DeterministicFinality.addFeatures(BlockchainFeatures.SmallerMinimalGeneratingBalance)
  private val defaultSettings = baseSettings
    .copy(minerSettings = baseSettings.minerSettings.copy(quorum = 0, microBlockInterval = 100.millis))
    .configure(_.copy(generationPeriodLength = 2))

  "Anyone can challenge" in withDomain(
    defaultSettings,
    AddrWithBalance.enoughBalances(committedGenerator) // thisNodeAcc has no AINT
  ) { d =>
    d.wallet.generateNewAccounts(1)

    log.debug("Append block2")
    d.appender.appendBlock(d.createBlock(strictTime = true, generator = committedGenerator))
    d.appendMicroBlock(TxHelpers.commitToGeneration(Height(3), sender = committedGenerator))

    log.debug("Append block3 with invalid state hash and challenge")
    val invalidStateHash = ByteStr.fill(DigestLength)(1)
    val invalidBlock = d.createBlock(
      strictTime = true,
      generator = committedGenerator,
      stateHash = Some(Some(invalidStateHash)),
      timestamp = Some(d.nextBlockTime(committedGenerator) + 1L) // HACK: challenger block timestamp will be better
    )
    d.appender.appendBlock(invalidBlock, requireAppended = false)

    withClue("Challenged: ") {
      d.blockchain.height shouldBe 3
      d.lastBlockId should not be invalidBlock.id()
      d.lastBlock.header.generator.toAddress shouldBe thisNodeAcc.toAddress
      d.lastBlock.header.challengedHeader should not be empty
    }

    withClue("Empty finalization header: ") {
      d.lastBlock.header.finalizationVoting shouldBe empty
    }
  }
}
