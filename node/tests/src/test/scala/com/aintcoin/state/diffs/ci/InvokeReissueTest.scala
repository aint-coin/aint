package com.aintcoin.state.diffs.ci
import com.aintcoin.TestValues.invokeFee
import com.aintcoin.db.WithDomain
import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.lang.directives.values.*
import com.aintcoin.lang.v1.compiler.TestCompiler
import com.aintcoin.test.PropSpec
import com.aintcoin.transaction.Asset.IssuedAsset
import com.aintcoin.transaction.TxHelpers.*

class InvokeReissueTest extends PropSpec with WithDomain {
  import DomainPresets.*

  property("invoke fails on reissue of foreign asset") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner)) { d =>
      val issueTx = issue()
      val asset   = IssuedAsset(issueTx.id())
      val dApp = TestCompiler(V5).compileContract(
        s"""
           | @Callable(i)
           | func default() = [
           |   Reissue(base58'$asset', 1, true)
           | ]
        """.stripMargin
      )
      d.appendBlock(issueTx)
      d.appendBlock(setScript(secondSigner, dApp))
      d.appendAndAssertFailed(invoke(), "Asset was issued by other address")
    }
  }

  property("set reissuable = false and try to reissue via invoke") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner)) { d =>
      val issueTx = issue(secondSigner)
      val asset   = IssuedAsset(issueTx.id())
      val dApp = TestCompiler(V5).compileContract(
        s"""
           | @Callable(i)
           | func default() =
           |   [
           |     Reissue(base58'$asset', 1, false)
           |   ]
         """.stripMargin
      )
      d.appendBlock(setScript(secondSigner, dApp), issueTx)
      d.appendAndAssertSucceed(invoke())
      d.appendAndAssertFailed(invoke(), "Asset is not reissuable")
    }
  }

  property("Reissue transaction for asset issued via invoke") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner)) { d =>
      val dApp = TestCompiler(V5).compileContract(
        s"""
           | @Callable(i)
           | func default() =
           |   [
           |     Issue("name", "description", 1000, 4, true, unit, 0)
           |   ]
         """.stripMargin
      )
      d.appendBlock(setScript(secondSigner, dApp))
      d.appendBlock(invoke(fee = invokeFee(issues = 1)))
      val asset = d.liquidSnapshot.assetStatics.head._1
      d.appendBlock(reissue(asset, secondSigner, 234))
      d.blockchain.assetDescription(asset).get.totalVolume shouldBe 1234
    }
  }
}
