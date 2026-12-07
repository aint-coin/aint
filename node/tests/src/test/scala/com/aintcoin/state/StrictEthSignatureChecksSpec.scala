package com.aintcoin.state

import com.aintcoin.db.WithDomain
import com.aintcoin.features.BlockchainFeatures.*
import com.aintcoin.test.*
import com.aintcoin.test.DomainPresets.{TransactionStateSnapshot, AintSettingsOps}

class StrictEthSignatureChecksSpec extends FreeSpec with WithDomain {
  "strict Ethereum signature checks" - {
    "are off before any of their features" in withDomain(TransactionStateSnapshot) { d =>
      d.blockchain.strictEthSignatureChecks shouldBe false
    }

    Seq(DeterministicFinality, AdjustedBlockRewardDistribution, FinalityImprovements).foreach { feature =>
      s"are on with ${feature.description} alone" in withDomain(TransactionStateSnapshot.addFeatures(feature)) { d =>
        d.blockchain.strictEthSignatureChecks shouldBe true
      }
    }
  }
}
