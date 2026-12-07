package com.aintcoin.test

import com.aintcoin.features.{BlockchainFeature, BlockchainFeatures}
import com.aintcoin.lang.directives.values.*
import com.aintcoin.settings.{FunctionalitySettings, AintSettings, loadConfig}

object DomainPresets {
  implicit class AintSettingsOps(val ws: AintSettings) extends AnyVal {
    def configure(transformF: FunctionalitySettings => FunctionalitySettings): AintSettings = {
      val functionalitySettings = transformF(ws.blockchainSettings.functionalitySettings)
      ws.copy(blockchainSettings = ws.blockchainSettings.copy(functionalitySettings = functionalitySettings))
    }

    def withFeatures(fs: BlockchainFeature*): AintSettings =
      configure(_.copy(preActivatedFeatures = fs.map(_.id -> 0).toMap))

    def addFeatures(fs: BlockchainFeature*): AintSettings = configure { functionalitySettings =>
      val newFeatures = functionalitySettings.preActivatedFeatures ++ fs.map(_.id -> 0)
      functionalitySettings.copy(preActivatedFeatures = newFeatures)
    }

    def setFeaturesHeight(fs: (BlockchainFeature, Int)*): AintSettings = configure { functionalitySettings =>
      val newFeatures = functionalitySettings.preActivatedFeatures ++ fs.map { case (f, height) => (f.id, height) }
      functionalitySettings.copy(preActivatedFeatures = newFeatures)
    }

    def withActivationPeriod(period: Int): AintSettings =
      configure(_.copy(featureCheckBlocksPeriod = period, blocksForFeatureActivation = period, doubleFeaturesPeriodsAfterHeight = 10000))

    def noFeatures(): AintSettings = {
      ws.copy(
        blockchainSettings = ws.blockchainSettings.copy(
          functionalitySettings = ws.blockchainSettings.functionalitySettings
            .copy(preActivatedFeatures = Map.empty)
        ),
        featuresSettings = ws.featuresSettings.copy(supported = Nil)
      )
    }
  }

  lazy val SettingsFromDefaultConfig: AintSettings = AintSettings.fromRootConfig(loadConfig(None))

  def domainSettingsWithFS(fs: FunctionalitySettings): AintSettings =
    SettingsFromDefaultConfig.copy(
      blockchainSettings = SettingsFromDefaultConfig.blockchainSettings.copy(functionalitySettings = fs)
    )

  def domainSettingsWithPreactivatedFeatures(fs: BlockchainFeature*): AintSettings =
    domainSettingsWithFeatures(fs.map(_ -> 0)*)

  def domainSettingsWithFeatures(fs: (BlockchainFeature, Int)*): AintSettings = {
    val defaultFS = SettingsFromDefaultConfig
      .noFeatures()
      .blockchainSettings
      .functionalitySettings
      .copy(lightNodeBlockFieldsAbsenceInterval = 0)

    domainSettingsWithFS(defaultFS.copy(preActivatedFeatures = fs.map { case (f, h) =>
      f.id -> h
    }.toMap))
  }

  val NG: AintSettings = domainSettingsWithPreactivatedFeatures(
    BlockchainFeatures.MassTransfer, // Removes limit of 100 transactions per block
    BlockchainFeatures.NG
  )

  val ScriptsAndSponsorship: AintSettings = NG
    .addFeatures(
      BlockchainFeatures.SmartAccounts,
      BlockchainFeatures.SmartAccountTrading,
      BlockchainFeatures.OrderV3,
      BlockchainFeatures.FeeSponsorship,
      BlockchainFeatures.DataTransaction,
      BlockchainFeatures.SmartAssets
    )
    .setFeaturesHeight(
      BlockchainFeatures.FeeSponsorship -> -NG.blockchainSettings.functionalitySettings.activationWindowSize(1)
    )

  val RideV3: AintSettings = ScriptsAndSponsorship.addFeatures(
    BlockchainFeatures.Ride4DApps
  )

  val RideV4: AintSettings = RideV3.addFeatures(
    BlockchainFeatures.BlockReward,
    BlockchainFeatures.BlockV5
  )

  val RideV4WithRewards: AintSettings = RideV4.addFeatures(BlockchainFeatures.BlockReward)

  val RideV5: AintSettings = RideV4.addFeatures(BlockchainFeatures.SynchronousCalls)

  val RideV6: AintSettings = RideV5.addFeatures(BlockchainFeatures.RideV6)

  val ConsensusImprovements: AintSettings = RideV6.addFeatures(BlockchainFeatures.ConsensusImprovements)

  val BlockRewardDistribution: AintSettings = ConsensusImprovements.addFeatures(BlockchainFeatures.BlockRewardDistribution)

  val ContinuationTransaction: AintSettings = RideV6
    .addFeatures(BlockchainFeatures.ContinuationTransaction)
    .copy(
      featuresSettings = RideV6.featuresSettings.copy(autoShutdownOnUnsupportedFeature = false)
    )

  val TransactionStateSnapshot: AintSettings = BlockRewardDistribution.addFeatures(BlockchainFeatures.LightNode)

  val DeterministicFinality: AintSettings = TransactionStateSnapshot.addFeatures(BlockchainFeatures.DeterministicFinality)
  val FinalityImprovements: AintSettings  = DeterministicFinality.addFeatures(BlockchainFeatures.FinalityImprovements)

  val AdjustedBlockRewardDistribution: AintSettings =
    DeterministicFinality.addFeatures(BlockchainFeatures.AdjustedBlockRewardDistribution)

  def settingsForRide(version: StdLibVersion): AintSettings =
    version match {
      case V1 => RideV3
      case V2 => RideV3
      case V3 => RideV3
      case V4 => RideV4
      case V5 => RideV5
      case V6 => RideV6
      case V7 => BlockRewardDistribution
      case V8 => TransactionStateSnapshot
      case V9 => DeterministicFinality
    }

  def mostRecent: AintSettings = RideV6
}
