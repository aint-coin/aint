package com.aintcoin.state

import com.aintcoin.common.state.ByteStr
import com.aintcoin.db.WithDomain
import com.aintcoin.db.WithState.AddrWithBalance
import com.aintcoin.test.*
import com.aintcoin.transaction.Asset.IssuedAsset
import com.aintcoin.transaction.TxHelpers

class CommonSpec extends FreeSpec with WithDomain {

  "Common Conditions" - {
    "Zero balance of absent asset" in {
      val sender         = TxHelpers.signer(1)
      val initialBalance = 1000
      val assetId        = Array.fill(32)(1.toByte)

      withDomain(balances = Seq(AddrWithBalance(sender.toAddress, initialBalance))) { d =>
        d.balance(sender.toAddress, IssuedAsset(ByteStr(assetId))) shouldEqual 0L
      }
    }
  }
}
