package com.aintcoin.generator.utils

import com.aintcoin.transaction.assets.IssueTransaction
import com.aintcoin.transaction.lease.LeaseTransaction

object Universe {
  @volatile var IssuedAssets: List[IssueTransaction] = Nil
  @volatile var Leases: List[LeaseTransaction]       = Nil
}
