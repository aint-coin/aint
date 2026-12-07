package com.aintcoin.ride.runner.input

import com.aintcoin.ride.runner.input.RideRunnerInputParser.given
import com.aintcoin.transaction.TxNonNegativeAmount
import pureconfig.ConfigReader

case class RideRunnerLeaseBalance(
    in: TxNonNegativeAmount = TxNonNegativeAmount.unsafeFrom(0),
    out: TxNonNegativeAmount = TxNonNegativeAmount.unsafeFrom(0)
) derives ConfigReader
