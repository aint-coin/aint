package com.aintcoin.lang.v1.traits.domain

import com.aintcoin.common.state.ByteStr

case class APair(amountAsset: Option[ByteStr], priceAsset: Option[ByteStr])
