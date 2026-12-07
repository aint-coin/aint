package com.aintcoin.blockchain

import com.aintcoin.block.SignedBlockHeader
import com.aintcoin.common.state.ByteStr

case class SignedBlockHeaderWithVrf(header: SignedBlockHeader, vrf: ByteStr, blockReward: Long)
