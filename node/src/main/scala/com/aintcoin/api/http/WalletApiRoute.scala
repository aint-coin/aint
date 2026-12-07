package com.aintcoin.api.http

import org.apache.pekko.http.scaladsl.server.Route
import com.aintcoin.common.utils.Base58
import com.aintcoin.settings.RestAPISettings
import com.aintcoin.wallet.Wallet
import play.api.libs.json.Json

case class WalletApiRoute(settings: RestAPISettings, wallet: Wallet) extends ApiRoute with AuthRoute {
  override lazy val route: Route = seed

  def seed: Route = (path("wallet" / "seed") & get & withAuth) {
    complete(Json.obj("seed" -> Base58.encode(wallet.seed)))
  }
}
