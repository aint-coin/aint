package com.aintcoin.transaction.smart

import cats.Id
import cats.syntax.semigroup.*
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.Global
import com.aintcoin.lang.directives.DirectiveSet
import com.aintcoin.lang.directives.values.{ContentType, ScriptType, StdLibVersion}
import com.aintcoin.lang.v1.CTX
import com.aintcoin.lang.v1.evaluator.ctx.EvaluationContext
import com.aintcoin.lang.v1.evaluator.ctx.impl.waves.WavesContext
import com.aintcoin.lang.v1.evaluator.ctx.impl.{CryptoContext, PureContext}
import com.aintcoin.lang.v1.traits.Environment
import com.aintcoin.state.*
import monix.eval.Coeval

import java.util

object BlockchainContext {

  type In = AintEnvironment.In

  private val cache = new util.HashMap[(StdLibVersion, Boolean, Boolean, Boolean, DirectiveSet), CTX[Environment]]()

  def build(
      version: StdLibVersion,
      nByte: Byte,
      in: Coeval[Environment.InputEntity],
      h: Coeval[Int],
      blockchain: Blockchain,
      isTokenContext: Boolean,
      isContract: Boolean,
      address: Environment.Tthis,
      txId: ByteStr,
      fixUnicodeFunctions: Boolean,
      useNewPowPrecision: Boolean,
      fixBigScriptField: Boolean,
      fixEcrecover: Boolean
  ): Either[String, EvaluationContext[Environment, Id]] =
    DirectiveSet(
      version,
      ScriptType.isAssetScript(isTokenContext),
      ContentType.isDApp(isContract)
    ).map { ds =>
      val environment = AintEnvironment(nByte, in, h, blockchain, address, ds, txId)
      build(ds, environment, fixUnicodeFunctions, useNewPowPrecision, fixBigScriptField, fixEcrecover)
    }

  def build(
      ds: DirectiveSet,
      environment: Environment[Id],
      fixUnicodeFunctions: Boolean,
      useNewPowPrecision: Boolean,
      fixBigScriptField: Boolean,
      fixEcrecover: Boolean
  ): EvaluationContext[Environment, Id] =
    cache
      .synchronized(
        cache.computeIfAbsent(
          (ds.stdLibVersion, fixUnicodeFunctions, useNewPowPrecision, fixBigScriptField, ds),
          { _ =>
            PureContext.build(ds.stdLibVersion, useNewPowPrecision).withEnvironment[Environment] |+|
              CryptoContext.build(Global, ds.stdLibVersion, fixEcrecover).withEnvironment[Environment] |+|
              WavesContext.build(Global, ds, fixBigScriptField)
          }
        )
      )
      .evaluationContext(environment)
}
