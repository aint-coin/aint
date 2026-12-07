package com.aintcoin.transaction

import com.aintcoin.account.Address

case class AssetAcc(account: Address, assetId: Option[Asset])
