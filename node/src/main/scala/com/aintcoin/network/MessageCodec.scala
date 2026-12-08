package com.aintcoin.network

import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto
import com.aintcoin.utils.ScorexLogging
import io.netty.channel.ChannelHandler.Sharable
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToMessageCodec

import java.util
import scala.util.{Failure, Success}

@Sharable
class MessageCodec(peerDatabase: PeerDatabase) extends MessageToMessageCodec[RawBytes, Message] with ScorexLogging {

  import BasicMessagesRepo.specsByCodes

  override def encode(ctx: ChannelHandlerContext, msg: Message, out: util.List[AnyRef]): Unit = {
    val encodedMsg = msg match {
      // Have no spec
      case r: RawBytes              => r
      case LocalScoreChanged(score) => RawBytes.from(ScoreSpec, score)
      case BlockForged(b)           => RawBytes.fromBlock(b)

      // With a spec
      case GetPeers                      => RawBytes.from(GetPeersSpec, GetPeers)
      case k: KnownPeers                 => RawBytes.from(PeersSpec, k)
      case g: GetBlock                   => RawBytes.from(GetBlockSpec, g)
      case m: MicroBlockInv              => RawBytes.from(MicroBlockInvSpec, m)
      case m: MicroBlockRequest          => RawBytes.from(MicroBlockRequestSpec, m)
      case g: GetSnapshot                => RawBytes.from(GetSnapsnotSpec, g)
      case m: MicroSnapshotRequest       => RawBytes.from(MicroSnapshotRequestSpec, m)
      case s: BlockSnapshotResponse      => RawBytes.from(BlockSnapshotResponseSpec, s)
      case s: MicroBlockSnapshotResponse => RawBytes.from(MicroBlockSnapshotResponseSpec, s)
      case e: EndorseBlock               => RawBytes.from(EndorseBlockSpec, e)

      case gs: GetSignatures => encodeGetSignatures(gs.signatures)
      case s: Signatures     => encodeSignatures(s.signatures)

      case _ =>
        throw new IllegalArgumentException(s"Can't send message $msg to $ctx (unsupported)")
    }

    out.add(encodedMsg)
  }

  // A block id is a block signature up to ProtoBlockVersion (the genesis id, crypto.SignatureLength bytes) and a header hash
  // after it (32 bytes). The fixed-width messages carry only the former and the length-prefixed ones only the latter, because
  // they store an id length in one signed byte, so the ids decide which message can express the list.
  private def encodeGetSignatures(ids: Seq[ByteStr]): RawBytes =
    if (isFixedWidth(ids)) RawBytes.from(GetSignaturesSpec, GetSignatures(ids))
    else RawBytes.from(GetBlockIdsSpec, GetSignatures(lengthPrefixed(ids)))

  private def encodeSignatures(ids: Seq[ByteStr]): RawBytes =
    if (isFixedWidth(ids)) RawBytes.from(SignaturesSpec, Signatures(ids))
    else RawBytes.from(BlockIdsSpec, Signatures(lengthPrefixed(ids)))

  private def isFixedWidth(ids: Seq[ByteStr]): Boolean = ids.forall(_.arr.length == crypto.SignatureLength)

  // Dropping an id the length-prefixed list cannot carry is safe: those are the signatures of pre-proto blocks, which the
  // receiver already has, and it asks for the ids it does not know.
  private def lengthPrefixed(ids: Seq[ByteStr]): Seq[ByteStr] = ids.filter(_.arr.length.isValidByte)

  override def decode(ctx: ChannelHandlerContext, msg: RawBytes, out: util.List[AnyRef]): Unit = {
    specsByCodes(msg.code).deserializeData(msg.data) match {
      case Success(x) => out.add(x)
      case Failure(e) => block(ctx, e)
    }
  }

  protected def block(ctx: ChannelHandlerContext, e: Throwable): Unit = {
    peerDatabase.blacklistAndClose(ctx.channel(), s"Invalid message. ${e.getMessage}")
  }
}
