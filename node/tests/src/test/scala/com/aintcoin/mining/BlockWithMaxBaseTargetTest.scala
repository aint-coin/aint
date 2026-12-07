package com.aintcoin.mining

import com.typesafe.config.ConfigFactory
import com.aintcoin.WithNewDBForEachTest
import com.aintcoin.account.KeyPair
import com.aintcoin.block.Block
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.consensus.PoSSelector
import com.aintcoin.db.DBCacheSettings
import com.aintcoin.features.BlockchainFeatures
import com.aintcoin.lagonaki.mocks.TestBlock
import com.aintcoin.mining.BlockWithMaxBaseTargetTest.Env
import com.aintcoin.settings.*
import com.aintcoin.state.*
import com.aintcoin.state.appender.BlockAppender
import com.aintcoin.state.diffs.ENOUGH_AMT
import com.aintcoin.state.utils.TestRocksDB
import com.aintcoin.test.{FreeSpec, HasSecurityManager}
import com.aintcoin.transaction.{BlockchainUpdater, GenesisTransaction}
import com.aintcoin.utils.BaseTargetReachedMaximum
import com.aintcoin.utx.UtxPoolImpl
import com.aintcoin.wallet.Wallet
import io.netty.channel.group.DefaultChannelGroup
import io.netty.util.concurrent.GlobalEventExecutor
import monix.eval.Task
import monix.execution.Scheduler
import monix.execution.schedulers.SchedulerService
import monix.reactive.Observable
import org.scalacheck.{Arbitrary, Gen}

import java.util.concurrent.TimeUnit
import scala.concurrent.Await
import scala.concurrent.duration.*

class BlockWithMaxBaseTargetTest extends FreeSpec with WithNewDBForEachTest with DBCacheSettings with HasSecurityManager {
  "base target limit" - {
    "node should stop if base target greater than maximum in block creation " in {
      withEnv { case Env(settings, pos, bcu, utxPoolStub, scheduler, account, lastBlock) =>
        val allChannels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE)
        val wallet      = Wallet(WalletSettings(None, Some("123"), None))
        val miner = new MinerImpl(
          allChannels,
          bcu,
          settings,
          ntpTime,
          utxPoolStub,
          BlockEndorser.Disabled,
          EndorsementStorage.Disabled,
          wallet,
          pos,
          scheduler,
          scheduler,
          Observable.empty
        )

        withSecurityManager(BaseTargetReachedMaximum) { signal =>
          try {
            miner.forgeBlock(account)
          } catch {
            case _: SecurityException => // NOP
          }

          signal.tryAcquire(10, TimeUnit.SECONDS)
        }
      }
    }

    "node should stop if base target greater than maximum in block append" in {
      withEnv { case Env(settings, pos, bcu, utxPoolStub, scheduler, _, lastBlock) =>
        withSecurityManager(BaseTargetReachedMaximum) { signal =>
          val blockAppendTask = BlockAppender(bcu, ntpTime, utxPoolStub, pos, BlockEndorser.Disabled, scheduler)(lastBlock, None)
            .onErrorRecoverWith[Any] { case _: SecurityException => Task.unit }
          Await.result(blockAppendTask.runToFuture(using scheduler), 1.minute)

          signal.tryAcquire(10, TimeUnit.SECONDS)
        }
      }
    }
  }

  def withEnv(f: Env => Unit): Unit = {
    val defaultWriter = TestRocksDB.withFunctionalitySettings(db, TestFunctionalitySettings.Stub)

    val settings0     = AintSettings.fromRootConfig(loadConfig(ConfigFactory.load()))
    val minerSettings = settings0.minerSettings.copy(quorum = 0)
    val blockchainSettings0 = settings0.blockchainSettings.copy(
      functionalitySettings = settings0.blockchainSettings.functionalitySettings.copy(preActivatedFeatures = Map(BlockchainFeatures.FairPoS.id -> 1))
    )
    val synchronizationSettings0 = settings0.synchronizationSettings.copy(maxBaseTarget = Some(1L))
    val settings = settings0.copy(
      blockchainSettings = blockchainSettings0,
      minerSettings = minerSettings,
      synchronizationSettings = synchronizationSettings0,
      featuresSettings = settings0.featuresSettings.copy(autoShutdownOnUnsupportedFeature = false)
    )

    val bcu =
      new BlockchainUpdaterImpl(defaultWriter, settings, ntpTime, ignoreBlockchainUpdateTriggers, (_, _) => Map.empty)
    val pos = PoSSelector(bcu, settings.synchronizationSettings.maxBaseTarget)

    val utxPoolStub = new UtxPoolImpl(ntpTime, bcu, settings0.utxSettings, settings.maxTxErrorLogSize, settings0.minerSettings.enable)
    val schedulerService: SchedulerService = Scheduler.singleThread("appender")

    try {

      val ts = ntpTime.correctedTime() - 60000
      val (account, firstBlock, secondBlock) =
        Gen
          .containerOfN[Array, Byte](32, Arbitrary.arbitrary[Byte])
          .map(bs => KeyPair(bs))
          .map { account =>
            val tx           = GenesisTransaction.create(account.toAddress, ENOUGH_AMT, ts + 1).explicitGet()
            val genesisBlock = TestBlock.create(ts + 2, List(tx)).block
            val secondBlock = TestBlock
              .create(
                ts + 3,
                genesisBlock.id(),
                Seq.empty,
                account
              )
              .block
            (account, genesisBlock, secondBlock)
          }
          .sample
          .get

      bcu.processBlock(firstBlock, firstBlock.header.generationSignature, snapshot = None, generatorSet = Seq.empty).explicitGet()

      f(Env(settings, pos, bcu, utxPoolStub, schedulerService, account, secondBlock))
    } finally {
      schedulerService.shutdown()
      utxPoolStub.close()
      bcu.shutdown()
      defaultWriter.close()
    }
  }
}

object BlockWithMaxBaseTargetTest {

  final case class Env(
      settings: AintSettings,
      pos: PoSSelector,
      bcu: Blockchain & BlockchainUpdater & NG,
      utxPool: UtxPoolImpl,
      schedulerService: SchedulerService,
      miner: KeyPair,
      lastBlock: Block
  )
}
