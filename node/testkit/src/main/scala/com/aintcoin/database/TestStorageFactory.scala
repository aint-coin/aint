package com.aintcoin.database

import com.google.common.util.concurrent.MoreExecutors
import com.aintcoin.events.BlockchainUpdateTriggers
import com.aintcoin.settings.AintSettings
import com.aintcoin.state.BlockchainUpdaterImpl
import com.aintcoin.utils.Time

object TestStorageFactory {
  def apply(
      settings: AintSettings,
      rdb: RDB,
      time: Time,
      blockchainUpdateTriggers: BlockchainUpdateTriggers
  ): (BlockchainUpdaterImpl, RocksDBWriter) = {
    val rocksDBWriter: RocksDBWriter = RocksDBWriter(
      rdb,
      settings.blockchainSettings,
      settings.dbSettings,
      settings.enableLightMode,
      Some(MoreExecutors.newDirectExecutorService())
    )
    (
      new BlockchainUpdaterImpl(rocksDBWriter, settings, time, blockchainUpdateTriggers, loadActiveLeases(rdb, _, _)),
      rocksDBWriter
    )
  }
}
