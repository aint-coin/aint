package com.aintcoin.ride.runner.input

import com.aintcoin.account.PublicKey
import com.aintcoin.account.PublicKeys.EmptyPublicKey
import com.aintcoin.common.state.ByteStr
import com.aintcoin.ride.runner.input.RideRunnerInputParser.given
import pureconfig.ConfigReader

case class RideRunnerBlock(
    timestamp: Long = System.currentTimeMillis(),
    baseTarget: Long = 130,
    generationSignature: ByteStr = ByteStr(new Array[Byte](64)),
    generatorPublicKey: PublicKey = EmptyPublicKey,
    VRF: Option[ByteStr] = None,
    blockReward: Long = 600_000_000L // 6 AINT
) derives ConfigReader
