package com.aintcoin.state

import com.aintcoin.account.PublicKey
import com.aintcoin.common.state.ByteStr
import play.api.libs.json.{Format, Json, OWrites}

case class AssetStaticInfo(id: ByteStr, source: TransactionId, issuer: PublicKey, decimals: Int, nft: Boolean)

object AssetStaticInfo {
  implicit val byteStrFormat: Format[ByteStr]   = com.aintcoin.utils.byteStrFormat
  implicit val format: OWrites[AssetStaticInfo] = Json.writes[AssetStaticInfo]
}
