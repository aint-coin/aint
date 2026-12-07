package com.aintcoin.transaction

import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto
import monix.eval.Coeval

trait FastHashId extends Proven {
  val id: Coeval[ByteStr] = Coeval.evalOnce(ByteStr(crypto.fastHash(bodyBytes())))
}
