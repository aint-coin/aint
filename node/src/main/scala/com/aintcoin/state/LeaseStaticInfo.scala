package com.aintcoin.state

import com.aintcoin.account.{Address, PublicKey}
import com.aintcoin.transaction.TxPositiveAmount

case class LeaseStaticInfo(
    sender: PublicKey,
    recipientAddress: Address,
    amount: TxPositiveAmount,
    sourceId: TransactionId,
    height: Height
)
