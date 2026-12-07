package com.wavesplatform.protobuf.block

import com.google.protobuf.ByteString
import com.aintcoin.common.utils.EitherExt2.explicitGet
import com.aintcoin.crypto.bls.BlsSignature
import com.wavesplatform.protobuf.*
import com.aintcoin.state.{GeneratorIndex, Height}

import scala.util.Try

object PBFinalizationVotings {
  def vanilla(pb: PBFinalizationVoting): Try[VanillaFinalizationVoting] = Try {
    val endorserCount = pb.endorserIndexes.size
    val sigBytes      = pb.aggregatedEndorsementSignature.toByteArray
    val endorsements =
      if (sigBytes.isEmpty) Nil
      else if (sigBytes.length != endorserCount * BlsSignature.SizeInBytes)
        throw new IllegalArgumentException(
          s"Invalid endorsement signature bytes length ${sigBytes.length}, expected ${endorserCount * BlsSignature.SizeInBytes} for $endorserCount endorsers"
        )
      else
        sigBytes.grouped(BlsSignature.SizeInBytes).map(b => BlsSignature(b).explicitGet()).toVector

    VanillaFinalizationVoting(
      GeneratorIndex.seq(pb.endorserIndexes),
      Height(pb.finalizedBlockHeight),
      endorsements,
      pb.conflictEndorsements.zipWithIndex.map { case (x, i) =>
        BlsSignature(x.signature.toByteArray).map(PBEndorseBlocks.vanilla(x, _)) match {
          case Left(e)  => throw new IllegalArgumentException(s"Error during parsing conflict endorsement #$i: $e")
          case Right(r) => r
        }
      }.toVector
    )
  }

  def protobuf(v: VanillaFinalizationVoting): PBFinalizationVoting = PBFinalizationVoting.of(
    GeneratorIndex.toInts(v.valid),
    v.finalizedHeight.toInt,
    ByteString.copyFrom(v.endorsements.flatMap(_.arr).toArray),
    v.conflict.map(PBEndorseBlocks.protobuf)
  )
}
