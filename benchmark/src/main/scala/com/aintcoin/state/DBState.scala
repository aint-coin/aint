package com.aintcoin.state

import com.aintcoin.Application
import com.aintcoin.account.AddressScheme
import com.aintcoin.common.state.ByteStr
import com.aintcoin.database.{RDB, RocksDBWriter}
import com.aintcoin.lang.directives.DirectiveSet
import com.aintcoin.settings.AintSettings
import com.aintcoin.transaction.smart.AintEnvironment
import com.aintcoin.utils.ScorexLogging
import monix.eval.Coeval
import org.openjdk.jmh.annotations.{Param, Scope, State, TearDown}

import java.io.File

@State(Scope.Benchmark)
abstract class DBState extends ScorexLogging {
  @Param(Array("waves.conf"))
  var configFile = ""

  lazy val settings: AintSettings = Application.loadApplicationConfig(Some(new File(configFile)).filter(_.exists()))

  lazy val rdb: RDB = RDB.open(settings.dbSettings)

  lazy val rocksDBWriter: RocksDBWriter = RocksDBWriter(
    rdb,
    settings.blockchainSettings,
    settings.dbSettings.copy(maxCacheSize = 1),
    settings.enableLightMode
  )

  AddressScheme.current = new AddressScheme { override val chainId: Byte = 'W' }

  lazy val environment = AintEnvironment(
    AddressScheme.current.chainId,
    Coeval.raiseError(new NotImplementedError("`tx` is not implemented")),
    Coeval(rocksDBWriter.height),
    rocksDBWriter,
    null,
    DirectiveSet.contractDirectiveSet,
    ByteStr.empty
  )

  @TearDown
  def close(): Unit = {
    rocksDBWriter.close()
    rdb.close()
  }
}
