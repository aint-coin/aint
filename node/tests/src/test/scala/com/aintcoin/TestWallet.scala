package com.aintcoin

import com.google.common.primitives.Longs
import com.aintcoin.common.state.ByteStr
import com.aintcoin.settings.WalletSettings
import com.aintcoin.wallet.Wallet

trait TestWallet {
  protected val testWallet: Wallet = TestWallet.instance
}

object TestWallet {
  private[TestWallet] lazy val instance = Wallet(WalletSettings(None, Some("123"), Some(ByteStr(Longs.toByteArray(System.nanoTime())))))
}
