package com.aintcoin.ride.runner.entrypoints.settings

import pureconfig.ConfigReader

import scala.concurrent.duration.FiniteDuration

case class AintPublicApiSettings(
    restApi: String,
    grpcApi: String,
    grpcBlockchainUpdatesApi: String,
    noDataTimeout: FiniteDuration
) derives ConfigReader
