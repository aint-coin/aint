package com.aintcoin.it

import com.aintcoin.account.{Address, AddressOrAlias, Alias}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.v1.traits.domain.Recipient

package object util {
  implicit class AddressOrAliasExt(val a: AddressOrAlias) extends AnyVal {
    def toRide: Recipient =
      a match {
        case address: Address => Recipient.Address(ByteStr(address.bytes))
        case alias: Alias     => Recipient.Alias(alias.name)
      }
  }
}
