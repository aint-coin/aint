package com.aintcoin.block

import com.aintcoin.block.Block.BlockId
import com.aintcoin.state.{StateSnapshot, TxMeta}

case class MicroBlockSnapshot(totalBlockId: BlockId, snapshots: Seq[(StateSnapshot, TxMeta.Status)])
