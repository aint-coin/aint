package com.aintcoin.extensions

import com.aintcoin.api.common.*
import com.aintcoin.common.state.ByteStr
import com.aintcoin.events.UtxEvent
import com.aintcoin.lang.ValidationError
import com.aintcoin.settings.AintSettings
import com.aintcoin.state.Blockchain
import com.aintcoin.transaction.smart.script.trace.TracedResult
import com.aintcoin.transaction.{DiscardedBlocks, Transaction}
import com.aintcoin.utils.Time
import com.aintcoin.utx.UtxPool
import com.aintcoin.wallet.Wallet
import monix.eval.Task
import monix.reactive.Observable

trait Context {
  def settings: AintSettings
  def blockchain: Blockchain
  def rollbackTo(blockId: ByteStr): Task[Either[ValidationError, DiscardedBlocks]]
  def time: Time
  def wallet: Wallet
  def utx: UtxPool

  def transactionsApi: CommonTransactionsApi
  def blocksApi: CommonBlocksApi
  def accountsApi: CommonAccountsApi
  def assetsApi: CommonAssetsApi
  def generatorsApi: CommonGeneratorsApi

  def broadcastTransaction(tx: Transaction): TracedResult[ValidationError, Boolean]
  def utxEvents: Observable[UtxEvent]
}
