package com.aintcoin.state.diffs.invoke

import cats.syntax.semigroup.*
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.features.BlockchainFeatures.{ConsensusImprovements, EcrecoverFix, SynchronousCalls}
import com.aintcoin.lang.Global
import com.aintcoin.lang.directives.values.{Account, DApp, StdLibVersion, V3}
import com.aintcoin.lang.directives.{DirectiveDictionary, DirectiveSet}
import com.aintcoin.lang.v1.evaluator.ctx.InvariableContext
import com.aintcoin.lang.v1.evaluator.ctx.impl.waves.WavesContext
import com.aintcoin.lang.v1.evaluator.ctx.impl.{CryptoContext, PureContext}
import com.aintcoin.lang.v1.traits.Environment
import com.aintcoin.state.Blockchain

object CachedDAppCTX {
  private val cache: Map[(StdLibVersion, Boolean, Boolean, Boolean), InvariableContext] =
    (for {
      version            <- DirectiveDictionary[StdLibVersion].all.filter(_ >= V3)
      useNewPowPrecision <- Seq(true, false)
      fixBigScriptField  <- Seq(true, false)
      fixEcrecover       <- Seq(true, false)
    } yield {
      val ctx = PureContext.build(version, useNewPowPrecision).withEnvironment[Environment] |+|
        CryptoContext.build(Global, version, fixEcrecover).withEnvironment[Environment] |+|
        WavesContext.build(Global, DirectiveSet(version, Account, DApp).explicitGet(), fixBigScriptField)
      ((version, useNewPowPrecision, fixBigScriptField, fixEcrecover), InvariableContext(ctx))
    }).toMap

  def get(version: StdLibVersion, b: Blockchain): InvariableContext =
    cache(
      (
        version,
        b.isFeatureActivated(SynchronousCalls) && b.height > b.settings.functionalitySettings.enforceTransferValidationAfter,
        b.isFeatureActivated(ConsensusImprovements),
        b.isFeatureActivated(EcrecoverFix)
      )
    )
}
