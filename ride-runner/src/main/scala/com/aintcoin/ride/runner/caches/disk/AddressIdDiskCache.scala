package com.aintcoin.ride.runner.caches.disk

import com.aintcoin.account.Address
import com.aintcoin.database.AddressId
import com.aintcoin.ride.runner.db.{ReadOnly, ReadWrite}

trait AddressIdDiskCache {
  def getAddress(addressId: AddressId)(implicit ctx: ReadOnly): Option[Address]
  def getAddressId(address: Address)(implicit ctx: ReadOnly): Option[AddressId]

  def getOrMkAddressId(address: Address)(implicit ctx: ReadWrite): AddressId
}
