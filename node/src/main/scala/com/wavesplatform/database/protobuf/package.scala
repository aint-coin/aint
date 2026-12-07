package com.wavesplatform.database

import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto.DigestLength
import com.wavesplatform.protobuf.*

package object protobuf {
  implicit class BlockMetaExt(final val blockMeta: BlockMeta) extends AnyVal {
    def id: ByteStr =
      (if (blockMeta.headerHash.size() == DigestLength) blockMeta.headerHash else blockMeta.signature).toByteStr
  }
}
