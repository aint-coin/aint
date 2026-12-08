package com.aintcoin.network

import java.nio.charset.StandardCharsets

import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto.{DigestLength, SignatureLength}
import com.aintcoin.test.FreeSpec
import com.aintcoin.transaction.assets.IssueTransaction
import com.aintcoin.transaction.{ProvenTransaction, Transaction}
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.embedded.EmbeddedChannel

class MessageCodecSpec extends FreeSpec {

  "should block a sender of invalid messages" in {
    val codec = new SpyingMessageCodec
    val ch    = new EmbeddedChannel(codec)

    ch.writeInbound(RawBytes(TransactionSpec.messageCode, "foo".getBytes(StandardCharsets.UTF_8)))
    ch.readInbound[IssueTransaction]()

    codec.blockCalls shouldBe 1
  }

  "should not block a sender of valid messages" in forAll(randomTransactionGen) { (origTx: Transaction & ProvenTransaction) =>
    val codec = new SpyingMessageCodec
    val ch    = new EmbeddedChannel(codec)

    ch.writeInbound(RawBytes.fromTransaction(origTx))
    val decodedTx = ch.readInbound[Transaction]()

    decodedTx shouldBe origTx
    codec.blockCalls shouldBe 0
  }

  "should encode a block id list in the only message that can carry it" in {
    // The genesis block id is the block signature, a proto block id is the header hash
    val genesisId = ByteStr(Array.fill(SignatureLength)(1: Byte))
    val protoIds = Seq(
      ByteStr(Array.fill(DigestLength)(2: Byte)),
      ByteStr(Array.fill(DigestLength)(3: Byte))
    )

    val ch = new EmbeddedChannel(new MessageCodec(PeerDatabase.NoOp))

    // At the genesis anchor the fixed-width message is the only one that can carry the 4627-byte id
    ch.writeOutbound(GetSignatures(Seq(genesisId)))
    val genesisAnchor = ch.readOutbound[RawBytes]()
    genesisAnchor.code shouldBe GetSignaturesSpec.messageCode
    GetSignaturesSpec.deserializeData(genesisAnchor.data).get.signatures shouldBe Seq(genesisId)

    // Behind a proto chain the anchors are header hashes, which the fixed-width message cannot carry
    ch.writeOutbound(GetSignatures(protoIds))
    val protoAnchor = ch.readOutbound[RawBytes]()
    protoAnchor.code shouldBe GetBlockIdsSpec.messageCode
    GetBlockIdsSpec.deserializeData(protoAnchor.data).get.signatures shouldBe protoIds

    // A reply that starts at the genesis block: the anchor, which only the fixed-width message can carry, is dropped
    ch.writeOutbound(Signatures(genesisId +: protoIds))
    val reply = ch.readOutbound[RawBytes]()
    reply.code shouldBe BlockIdsSpec.messageCode
    BlockIdsSpec.deserializeData(reply.data).get.signatures shouldBe protoIds

    // Block signatures only: still a fixed-width list
    ch.writeOutbound(Signatures(Seq(genesisId)))
    val signaturesReply = ch.readOutbound[RawBytes]()
    signaturesReply.code shouldBe SignaturesSpec.messageCode
    SignaturesSpec.deserializeData(signaturesReply.data).get.signatures shouldBe Seq(genesisId)
  }

  "should still accept a fixed-width block id list from an older peer" in {
    val ch = new EmbeddedChannel(new MessageCodec(PeerDatabase.NoOp))
    ch.writeInbound(RawBytes.from(SignaturesSpec, Signatures(Seq(ByteStr(Array.fill(SignatureLength)(1: Byte))))))
    ch.readInbound[Signatures]().signatures shouldBe Seq(ByteStr(Array.fill(SignatureLength)(1: Byte)))
  }

  private class SpyingMessageCodec extends MessageCodec(PeerDatabase.NoOp) {
    var blockCalls = 0

    override def block(ctx: ChannelHandlerContext, e: Throwable): Unit = {
      blockCalls += 1
    }
  }

}
