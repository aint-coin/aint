package com.aintcoin.state.diffs.ci
import com.aintcoin.TestValues.invokeFee
import com.aintcoin.account.Alias
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.db.WithDomain
import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.lang.directives.values.V5
import com.aintcoin.lang.v1.ContractLimits
import com.aintcoin.lang.v1.FunctionHeader.User
import com.aintcoin.lang.v1.compiler.Terms.{ARR, CONST_LONG, FUNCTION_CALL}
import com.aintcoin.lang.v1.compiler.TestCompiler
import com.wavesplatform.protobuf.transaction.PBTransactions
import com.aintcoin.state.diffs.ENOUGH_AMT
import com.aintcoin.state.diffs.FeeValidation.FeeUnit
import com.aintcoin.test.{PropSpec, produce}
import com.aintcoin.transaction.Asset.{IssuedAsset, Waves}
import com.aintcoin.transaction.Proofs
import com.aintcoin.transaction.TransactionValidationOps
import com.aintcoin.transaction.TxHelpers.*
import com.aintcoin.transaction.TxVersion.{V1, V2}
import com.aintcoin.transaction.smart.InvokeScriptTransaction
import com.aintcoin.transaction.smart.InvokeScriptTransaction.Payment

class InvokeValidationTest extends PropSpec with WithDomain {
  import DomainPresets.*

  property("invoke by alias with wrong chainId") {
    withDomain(RideV5) { d =>
      val alias = Alias.fromString("alias:X:alias", Some('X'.toByte)).explicitGet()
      d.appendBlockE(invoke(alias)) should produce("Address belongs to another network: expected: 84(T), actual: 88(X)")
    }
  }

  property("invoke unexisting function") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner)) { d =>
      val script = TestCompiler(V5).compileContract(
        """
          | @Callable(i)
          | func f() = []
        """.stripMargin
      )
      d.appendBlock(setScript(secondSigner, script))
      d.appendBlockE(invoke(func = Some("g"))) should produce("@Callable function 'g' doesn't exist in the script")
    }
  }

  property("invoke address without script") {
    withDomain(RideV5) { d =>
      d.appendBlockE(invoke()) should produce(s"No contract at address $secondAddress")
    }
  }

  property("invoke address with set expression") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner)) { d =>
      val expression = TestCompiler(V5).compileExpression("true")
      d.appendBlock(setScript(secondSigner, expression))
      d.appendBlockE(invoke()) should produce("Trying to call dApp on the account with expression script")
    }
  }

  property("sync invoke address with set expression") {
    withDomain(RideV5, AddrWithBalance.enoughBalances(secondSigner, signer(2))) { d =>
      val dApp = TestCompiler(V5).compileContract(
        s"""
           | @Callable(i)
           | func default() = {
           |   strict r = invoke(Address(base58'${signer(2).toAddress}'), "f", [], [])
           |   []
           | }
         """.stripMargin
      )
      val expression = TestCompiler(V5).compileExpression("true")
      d.appendBlock(setScript(secondSigner, dApp), setScript(signer(2), expression))
      d.appendBlockE(invoke()) should produce("Trying to call dApp on the account with expression script")
    }
  }

  property("invoke payment balance in Waves should be checked before script execution only if spending exceeds fee, in asset — always") {
    withDomain(RideV5, Seq(AddrWithBalance(secondAddress, ENOUGH_AMT), AddrWithBalance(signer(2).toAddress, invokeFee))) { d =>
      val script = TestCompiler(V5).compileContract(
        """
          | @Callable(i)
          | func default() = if (true) then throw() else []
        """.stripMargin
      )
      d.appendBlock(setScript(secondSigner, script))

      // Waves payment and fee
      d.appendBlockE(invoke(invoker = signer(2), payments = Seq(Payment(invokeFee, Waves)))) should produce(
        "Explicit script termination"
      )
      d.appendBlockE(invoke(invoker = signer(2), payments = Seq(Payment(invokeFee + 1, Waves)))) should produce(
        "Attempt to transfer unavailable funds: " +
          "Transaction application leads to negative waves balance to (at least) temporary negative state, " +
          "current balance equals 500000, spends equals -1000001, result is -500001"
      )

      // asset payment and Waves fee
      val i     = issue()
      val asset = IssuedAsset(i.id.value())
      d.appendBlock(i)
      d.appendBlockE(invoke(invoker = signer(2), payments = Seq(Payment(1, asset)))) should produce(
        "Attempt to transfer unavailable funds: " +
          s"Transaction application leads to negative asset '$asset' balance to (at least) temporary negative state, " +
          "current balance is 0, spends equals -1, result is -1"
      )

      // asset payment and asset fee
      d.appendBlock(sponsor(asset, Some(FeeUnit)), transfer(defaultSigner, signer(2).toAddress, invokeFee, asset))
      d.appendBlockE(invoke(invoker = signer(2), payments = Seq(Payment(1, asset)), feeAssetId = asset)) should produce(
        "Attempt to transfer unavailable funds: " +
          s"Transaction application leads to negative asset '$asset' balance to (at least) temporary negative state, " +
          "current balance is 500000, spends equals -500001, result is -1"
      )
    }
  }

  property("invoke tx size limit counts the ML-DSA key and proof") {
    def array(size: Int): ARR = ARR(Vector.fill(size)(CONST_LONG(1)), 0, false).explicitGet()

    // A signed v1 invoke serializes a 2592-byte key and a 4627-byte proof, so the pre-PQC 5 KiB cap rejected all of
    // them; the limit is the 5 KiB payload budget plus those two.
    val txV1 = invoke(defaultAddress, Some("f"), Seq(array(557)), version = V1)
    txV1.bytes().length shouldBe 12303
    txV1.validatedEither should beRight

    def tooBigTxV1 = InvokeScriptTransaction.create(
      1.toByte,
      defaultSigner.publicKey,
      defaultAddress,
      Some(FUNCTION_CALL(User("f"), List(array(1076)))),
      Seq.empty,
      1,
      Waves,
      1,
      Proofs.empty,
      defaultAddress.chainId
    ).explicitGet()

    txV1.copy(proofs = Proofs.empty).bytes().length shouldBe 7674
    (the[Exception] thrownBy tooBigTxV1).getMessage shouldBe
      s"GenericError(InvokeScriptTransaction bytes length = 12345 exceeds limit = ${ContractLimits.MaxInvokeScriptSizeInBytes})"

    // v2 is measured on the protobuf invoke data alone, so it keeps the 5 KiB payload budget.
    val txV2       = invoke(defaultAddress, Some("f"), Seq(array(564)), version = V2)
    def tooBigTxV2 = InvokeScriptTransaction.create(
      2.toByte,
      defaultSigner.publicKey,
      defaultAddress,
      Some(FUNCTION_CALL(User("f"), List(array(1367)))),
      Seq.empty,
      1,
      Waves,
      1,
      Proofs.empty,
      defaultAddress.chainId
    ).explicitGet()
    PBTransactions.toPBInvokeScriptData(txV2.dApp, txV2.funcCallOpt, txV2.payments).toByteArray.length shouldBe 5120
    (the[Exception] thrownBy tooBigTxV2).getMessage shouldBe
      s"GenericError(InvokeScriptTransaction bytes length = 12347 exceeds limit = ${ContractLimits.MaxInvokeScriptSizeInBytes})"
  }
}
