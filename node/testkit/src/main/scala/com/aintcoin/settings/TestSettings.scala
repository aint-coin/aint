package com.aintcoin.settings

import com.typesafe.config.ConfigFactory
import com.aintcoin.features.BlockchainFeatures

object TestSettings {
  val Default: AintSettings = AintSettings.fromRootConfig(ConfigFactory.load())

  implicit class AintSettingsExt(val ws: AintSettings) extends AnyVal {
    def withFunctionalitySettings(fs: FunctionalitySettings): AintSettings =
      ws.copy(blockchainSettings = ws.blockchainSettings.copy(functionalitySettings = fs))

    def withNG: AintSettings =
      ws.withFunctionalitySettings(
        ws.blockchainSettings.functionalitySettings.copy(
          blockVersion3AfterHeight = 0,
          preActivatedFeatures = ws.blockchainSettings.functionalitySettings.preActivatedFeatures ++ Map(BlockchainFeatures.NG.id -> 0)
        )
      )
  }
}
