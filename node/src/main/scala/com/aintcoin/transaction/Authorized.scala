package com.aintcoin.transaction
import com.aintcoin.account.PublicKey

trait Authorized {
  def sender: PublicKey
}
