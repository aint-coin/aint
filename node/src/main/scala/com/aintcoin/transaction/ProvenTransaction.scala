package com.aintcoin.transaction

import com.aintcoin.account.PrivateKey
import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto

trait ProvenTransaction extends Proven { this: Transaction =>
  type T <: Transaction
  def addProof(proof: ByteStr): T
}

object ProvenTransaction {
  extension (p: ProvenTransaction) {
    def signWith(privateKey: PrivateKey): p.T = p.addProof(crypto.sign(privateKey, p.bodyBytes()))
  }
}
