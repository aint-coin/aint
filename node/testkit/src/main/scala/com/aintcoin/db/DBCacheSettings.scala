package com.aintcoin.db
import com.typesafe.config.ConfigFactory
import com.aintcoin.settings.AintSettings

trait DBCacheSettings {
  lazy val dbSettings        = AintSettings.fromRootConfig(ConfigFactory.load()).dbSettings
  lazy val maxCacheSize: Int = dbSettings.maxCacheSize
}
