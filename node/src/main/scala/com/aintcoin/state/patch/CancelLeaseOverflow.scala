package com.aintcoin.state.patch

import cats.implicits.catsSyntaxSemigroup
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.state.patch.CancelAllLeases.CancelledLeases
import com.aintcoin.state.{Blockchain, StateSnapshot}

case object CancelLeaseOverflow extends PatchAtHeight('W' -> 795000) {
  def apply(blockchain: Blockchain): StateSnapshot = {
    val patch = readPatchData[CancelledLeases]()
    StateSnapshot.ofLeaseBalances(patch.balances, blockchain).explicitGet() |+| StateSnapshot(cancelledLeases = patch.leaseStates)
  }
}
