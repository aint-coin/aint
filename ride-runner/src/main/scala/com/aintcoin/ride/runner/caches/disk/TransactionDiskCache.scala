package com.aintcoin.ride.runner.caches.disk

import com.aintcoin.ride.runner.caches.RemoteData
import com.aintcoin.ride.runner.db.{ReadOnly, ReadWrite}
import com.aintcoin.state.{Height, TransactionId}

trait TransactionDiskCache {
  def getHeight(id: TransactionId)(implicit ctx: ReadOnly): RemoteData[Height]
  def setHeight(id: TransactionId, height: RemoteData[Height])(implicit ctx: ReadWrite): Unit
  def updateHeightIfExist(id: TransactionId, height: RemoteData[Height])(implicit ctx: ReadWrite): Unit
  def removeAllFrom(fromHeight: Height)(implicit ctx: ReadWrite): Seq[TransactionId]
}
