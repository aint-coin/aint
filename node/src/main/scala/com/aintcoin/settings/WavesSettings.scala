package com.aintcoin.settings

import com.typesafe.config.{Config, ConfigFactory}
import com.aintcoin.metrics.Metrics
import scala.concurrent.duration.FiniteDuration
import pureconfig.*

case class AintSettings(
    directory: String,
    ntpServer: String,
    maxTxErrorLogSize: Int,
    dbSettings: DBSettings,
    extensions: Seq[String],
    extensionsShutdownTimeout: FiniteDuration,
    networkSettings: NetworkSettings,
    walletSettings: WalletSettings,
    blockchainSettings: BlockchainSettings,
    minerSettings: MinerSettings,
    restAPISettings: RestAPISettings,
    synchronizationSettings: SynchronizationSettings,
    utxSettings: UtxSettings,
    featuresSettings: FeaturesSettings,
    rewardsSettings: RewardsVotingSettings,
    metrics: Metrics.Settings,
    enableLightMode: Boolean,
    config: Config
)

object AintSettings {
  def fromRootConfig(rootConfig: Config): AintSettings = {
    val aintConfig       = rootConfig.getConfig("aint")
    val aintConfigSource = ConfigSource.fromConfig(aintConfig)

    val directory                 = aintConfigSource.at("directory").loadOrThrow[String]
    val ntpServer                 = aintConfigSource.at("ntp-server").loadOrThrow[String]
    val maxTxErrorLogSize         = aintConfigSource.at("max-tx-error-log-size").loadOrThrow[Int]
    val dbSettings                = aintConfigSource.at("db").loadOrThrow[DBSettings]
    val extensions                = aintConfigSource.at("extensions").loadOrThrow[Seq[String]]
    val extensionsShutdownTimeout = aintConfigSource.at("extensions-shutdown-timeout").loadOrThrow[FiniteDuration]
    val networkSettings           = aintConfigSource.at("network").loadOrThrow[NetworkSettings]
    val walletSettings            = aintConfigSource.at("wallet").loadOrThrow[WalletSettings]
    val blockchainSettings        = aintConfigSource.at("blockchain").loadOrThrow[BlockchainSettings]
    val minerSettings             = aintConfigSource.at("miner").loadOrThrow[MinerSettings]
    val restAPISettings           = aintConfigSource.at("rest-api").loadOrThrow[RestAPISettings]
    val synchronizationSettings   = aintConfigSource.at("synchronization").loadOrThrow[SynchronizationSettings]
    val utxSettings               = aintConfigSource.at("utx").loadOrThrow[UtxSettings]
    val featuresSettings          = aintConfigSource.at("features").loadOrThrow[FeaturesSettings]
    val rewardsSettings           = aintConfigSource.at("rewards").loadOrThrow[RewardsVotingSettings]
    val metrics                   = ConfigSource.fromConfig(rootConfig).at("metrics").loadOrThrow[Metrics.Settings] // TODO: Move to aint section
    val enableLightMode           = aintConfigSource.at("enable-light-mode").loadOrThrow[Boolean]

    AintSettings(
      directory,
      ntpServer,
      maxTxErrorLogSize,
      dbSettings,
      extensions,
      extensionsShutdownTimeout,
      networkSettings,
      walletSettings,
      blockchainSettings,
      minerSettings,
      restAPISettings,
      synchronizationSettings,
      utxSettings,
      featuresSettings,
      rewardsSettings,
      metrics,
      enableLightMode,
      rootConfig
    )
  }

  def default(): AintSettings = fromRootConfig(ConfigFactory.load())
}
