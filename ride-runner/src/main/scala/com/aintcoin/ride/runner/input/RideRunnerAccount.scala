package com.aintcoin.ride.runner.input

import com.aintcoin.account.Alias
import com.aintcoin.ride.runner.input.RideRunnerInputParser.given
import com.aintcoin.transaction.Asset.IssuedAsset
import com.aintcoin.transaction.{Asset, TxNonNegativeAmount}
import pureconfig.ConfigReader

/** @param data
  *   Some(Map.empty) means the data was here
  */
case class RideRunnerAccount(
    assetBalances: Map[IssuedAsset, TxNonNegativeAmount] = Map.empty,
    regularBalance: Option[TxNonNegativeAmount] = None,
    leasing: Option[RideRunnerLeaseBalance] = None,
    generatingBalance: Option[TxNonNegativeAmount] = None,
    data: Option[Map[String, RideRunnerDataEntry]] = None,
    aliases: List[Alias] = Nil,
    scriptInfo: Option[RideRunnerScriptInfo] = None
) derives ConfigReader {
  def balance(mayBeAssetId: Asset): Option[Long] = mayBeAssetId.fold(regularBalance)(assetBalances.get).map(_.value)
}
