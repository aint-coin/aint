package com.aintcoin.ride.runner.caches.disk

import com.aintcoin.account.{Address, Alias}
import com.aintcoin.ride.runner.caches.RemoteData
import com.aintcoin.ride.runner.db.{ReadOnly, ReadWrite}
import com.aintcoin.state.Height

trait AliasDiskCache {
  def getAddress(key: Alias)(implicit ctx: ReadOnly): RemoteData[Address]
  def setAddress(atHeight: Height, key: Alias, address: RemoteData[Address])(implicit ctx: ReadWrite): Unit
  def removeAllFrom(fromHeight: Height)(implicit ctx: ReadWrite): Vector[Alias]
}
