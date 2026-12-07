package com.aintcoin.it.sync.transactions

import com.aintcoin.common.state.ByteStr
import com.aintcoin.it.IntegrationSuiteWithThreeAddresses
import com.aintcoin.it.sync.calcDataFee
import com.aintcoin.state.BinaryDataEntry

import scala.concurrent.duration.*

trait OverflowBlock { self: IntegrationSuiteWithThreeAddresses =>
  // Hack to bypass instant micro mining
  def overflowBlock(): Unit = {
    import com.aintcoin.it.api.SyncHttpApi.*
    val entries = List.tabulate(4)(n => BinaryDataEntry(n.toString, ByteStr(Array.fill(32724)(n.toByte))))
    val fee     = calcDataFee(entries, 1)
    for (i <- 1 to 8) {
      sender.putData(sender.keyPair, entries, fee + i)
    }
    sender.waitFor("empty utx")(n => n.utxSize, (utxSize: Int) => utxSize == 0, 100.millis)
  }
}
