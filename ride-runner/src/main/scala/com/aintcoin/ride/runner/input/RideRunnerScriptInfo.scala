package com.aintcoin.ride.runner.input

import com.aintcoin.account.PublicKey
import com.aintcoin.account.PublicKeys.EmptyPublicKey
import com.aintcoin.lang.script.Script

case class RideRunnerScriptInfo(
    publicKey: PublicKey = EmptyPublicKey,
    script: Script
)
