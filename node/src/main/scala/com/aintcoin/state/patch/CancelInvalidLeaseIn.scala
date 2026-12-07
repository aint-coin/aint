package com.aintcoin.state.patch

import com.aintcoin.account.Address
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.state.*

case object CancelInvalidLeaseIn extends PatchAtHeight('W' -> 1060000) {
  def apply(blockchain: Blockchain): StateSnapshot =
    StateSnapshot.ofLeaseBalances(readPatchData[Map[Address, LeaseBalance]](), blockchain).explicitGet()
}
