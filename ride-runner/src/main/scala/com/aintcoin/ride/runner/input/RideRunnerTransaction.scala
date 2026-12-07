package com.aintcoin.ride.runner.input

import com.aintcoin.account.PublicKeys.EmptyPublicKey
import com.aintcoin.account.{AddressOrAlias, PublicKey}
import com.aintcoin.transaction.Asset
import com.aintcoin.transaction.Asset.Waves

case class RideRunnerTransaction(
    amount: Long = 1,
    assetId: Asset = Waves,
    fee: Long = 100_000,
    feeAssetId: Asset = Waves,
    recipient: AddressOrAlias,
    senderPublicKey: PublicKey = EmptyPublicKey,
    height: Option[Int] = None,
    timestamp: Long = System.currentTimeMillis(),
    proofs: List[StringOrBytesAsByteArray] = Nil,
    version: Byte = 3,
    attachment: StringOrBytesAsByteArray = StringOrBytesAsByteArray(Array.empty[Byte])
)
