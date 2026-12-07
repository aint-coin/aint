package com.aintcoin.state

import com.aintcoin.block.Block.BlockId
import com.aintcoin.common.state.ByteStr

case class BlockMinerInfo(baseTarget: Long, generationSignature: ByteStr, timestamp: Long, blockId: BlockId)
