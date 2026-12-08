package com.aintcoin.events

import com.aintcoin.events.FakeObserver.*
import com.wavesplatform.events.api.grpc.protobuf.SubscribeRequest
import com.wavesplatform.events.protobuf.TransactionMetadata
import com.wavesplatform.protobuf.*
import com.aintcoin.test.*
import com.aintcoin.test.DomainPresets.RideV6
import com.aintcoin.transaction.assets.exchange.*
import com.aintcoin.transaction.{Asset, TxHelpers}

class MetadataSpec extends FreeSpec with WithBUDomain {
  "BlockchainUpdates returns correct metadata for supported transaction types" in withDomainAndRepo(RideV6) { (d, r) =>
    val genesisAddress = TxHelpers.signer(100)

    d.appendBlock(TxHelpers.genesis(genesisAddress.toAddress, 100000.waves))

    val issuer = TxHelpers.signer(50)
    val issue  = TxHelpers.issue(issuer, decimals = 2)

    val matcher = TxHelpers.signer(200)

    val wavesOrder = TxHelpers.order(
      OrderType.SELL,
      issue.asset,
      Asset.Waves,
      amount = 100L,
      price = 1.waves,
      sender = issuer,
      matcher = matcher,
      version = Order.V4
    )

    val buyOrderSender = TxHelpers.signer(202)
    val buyOrder = TxHelpers.order(
      OrderType.BUY,
      issue.asset,
      Asset.Waves,
      amount = 100L,
      price = 1.waves,
      sender = buyOrderSender,
      matcher = matcher,
      version = Order.V4
    )

    val exchange = TxHelpers.exchange(
      buyOrder,
      wavesOrder,
      matcher,
      100L,
      1.waves,
      version = 3.toByte
    )

    val massTransfer = TxHelpers.massTransfer(
      genesisAddress,
      Seq(
        issuer.toAddress         -> 100.waves,
        matcher.toAddress        -> 100.waves,
        buyOrderSender.toAddress -> 100.waves
      ),
      fee = 0.003.waves
    )

    d.appendBlock(
      massTransfer,
      issue,
      exchange
    )

    val txMetadata = r
      .createFakeObserver(SubscribeRequest.of(1, 2))
      .fetchAllEvents(d.blockchain, 2)
      .map(_.getUpdate.getAppend.transactionsMetadata)

    txMetadata shouldEqual Seq(
      Seq(
        TransactionMetadata()
      ),
      Seq(
        TransactionMetadata(
          genesisAddress.toAddress.toByteString,
          TransactionMetadata.Metadata.MassTransfer(
            TransactionMetadata.MassTransferMetadata(
              Seq(issuer.toAddress, matcher.toAddress, buyOrderSender.toAddress).map(_.toByteString)
            )
          )
        ),
        TransactionMetadata(
          issuer.toAddress.toByteString
        ),
        TransactionMetadata(
          matcher.toAddress.toByteString,
          TransactionMetadata.Metadata.Exchange(
            TransactionMetadata.ExchangeMetadata(
              Seq(exchange.order1.id().toByteString, exchange.order2.id().toByteString),
              Seq(exchange.order1.senderAddress.toByteString, exchange.order2.senderAddress.toByteString),
              Seq(exchange.order1.senderPublicKey.toByteString, exchange.order2.senderPublicKey.toByteString)
            )
          )
        )
      )
    )
  }

}
