package com.aintcoin.state

import java.util.concurrent.TimeUnit

import com.aintcoin.account.KeyPair
import com.aintcoin.common.state.ByteStr
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.lang.directives.values.*
import com.aintcoin.lang.script.v1.ExprScript
import com.aintcoin.lang.utils.*
import com.aintcoin.lang.v1.compiler.ExpressionCompiler
import com.aintcoin.lang.v1.parser.Parser
import com.aintcoin.settings.FunctionalitySettings
import com.aintcoin.state.StateSyntheticBenchmark.*
import com.aintcoin.transaction.Asset.Waves
import com.aintcoin.transaction.{Proofs, Transaction}
import com.aintcoin.transaction.smart.SetScriptTransaction
import com.aintcoin.transaction.transfer.*
import org.openjdk.jmh.annotations.*
import org.scalacheck.Gen

@OutputTimeUnit(TimeUnit.MILLISECONDS)
@BenchmarkMode(Array(Mode.AverageTime))
@Threads(1)
@Fork(1)
@Warmup(iterations = 10)
@Measurement(iterations = 10)
class StateSyntheticBenchmark {

  @Benchmark
  def appendBlock_test(db: St): Unit = db.genAndApplyNextBlock()

  @Benchmark
  def appendBlock_smart_test(db: SmartSt): Unit = db.genAndApplyNextBlock()

}

object StateSyntheticBenchmark {

  @State(Scope.Benchmark)
  class St extends BaseState {
    protected override def txGenP(sender: KeyPair, ts: Long): Gen[Transaction] =
      for {
        amount    <- Gen.choose(1L, waves(1))
        recipient <- accountGen
      } yield TransferTransaction.create(1.toByte, sender.publicKey, recipient.toAddress, Waves, amount, Waves, 100000, ByteStr.empty, ts, Proofs.empty).map(_.signWith(sender.privateKey)).explicitGet()
  }

  @State(Scope.Benchmark)
  class SmartSt extends BaseState {

    override protected def updateFunctionalitySettings(base: FunctionalitySettings): FunctionalitySettings = {
      base.copy(preActivatedFeatures = Map(4.toShort -> 0))
    }

    protected override def txGenP(sender: KeyPair, ts: Long): Gen[Transaction] =
      for {
        recipient: KeyPair <- accountGen
        amount             <- Gen.choose(1L, waves(1))
      } yield TransferTransaction
        .create(2.toByte, sender.publicKey, recipient.toAddress, Waves, amount, Waves, 1000000, ByteStr.empty, ts, Proofs.empty)
        .map(_.signWith(sender.privateKey))
        .explicitGet()

    @Setup
    override def init(): Unit = {
      super.init()

      val textScript    = "sigVerify(tx.bodyBytes,tx.proofs[0],tx.senderPublicKey)"
      val untypedScript = Parser.parseExpr(textScript).get.value
      val typedScript   = ExpressionCompiler(compilerContext(V1, Expression, isAssetScript = false), V1, untypedScript).explicitGet()._1

      val setScriptBlock = nextBlock(
        Seq(
          SetScriptTransaction
            .create(1.toByte, richAccount.publicKey, Some(ExprScript(typedScript).explicitGet()), 1000000, System.currentTimeMillis(), Proofs.empty)
            .map(_.signWith(richAccount.privateKey))
            .explicitGet()
        )
      )

      applyBlock(setScriptBlock)
    }
  }

}
