package com.aintcoin.ride.runner.caches.disk

import com.aintcoin.ride.runner.caches.RemoteData
import com.aintcoin.ride.runner.db.{ReadOnly, ReadWrite}
import com.aintcoin.state.Height

trait DiskCache[KeyT, ValueT] {
  def get(maxHeight: Height, key: KeyT)(implicit ctx: ReadOnly): RemoteData[ValueT]

  def set(atHeight: Height, key: KeyT, data: RemoteData[ValueT])(implicit ctx: ReadWrite): Unit

  /** @return The latest present (after the deletion) record */
  def removeFrom(fromHeight: Height, key: KeyT)(implicit ctx: ReadWrite): RemoteData[ValueT]

  /** @return Removed keys */
  def removeAllFrom(fromHeight: Height)(implicit ctx: ReadWrite): List[KeyT]
}

object DiskCache {
  def empty[KeyT, ValueT]: DiskCache[KeyT, ValueT] = new DiskCache[KeyT, ValueT] {
    override def get(maxHeight: Height, key: KeyT)(implicit ctx: ReadOnly): RemoteData[ValueT]             = RemoteData.Unknown
    override def set(atHeight: Height, key: KeyT, data: RemoteData[ValueT])(implicit ctx: ReadWrite): Unit = {}
    override def removeFrom(fromHeight: Height, key: KeyT)(implicit ctx: ReadWrite): RemoteData[ValueT]    = RemoteData.Unknown
    override def removeAllFrom(fromHeight: Height)(implicit ctx: ReadWrite): List[KeyT]                    = List.empty
  }
}
