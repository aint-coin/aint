package com.aintcoin.block

import com.aintcoin.crypto.bls.BlsSignature
import com.aintcoin.state.{GeneratorIndex, Height}
import com.aintcoin.transaction.TxValidationError.GenericError

/** @param endorsements One ML-DSA signature per valid endorser (in the same order as `valid`). Empty if there is no valid endorsement (except
  *   miner's one). ML-DSA does not support aggregation, so individual signatures are kept instead of an aggregated BLS signature.
  */
case class FinalizationVoting(
    valid: Seq[GeneratorIndex],
    finalizedHeight: Height,
    endorsements: Seq[BlsSignature],
    conflict: Seq[BlockEndorsement]
) {
  def withValid(endorserIdxs: Iterable[GeneratorIndex], endorserSigs: Iterable[BlsSignature]): Either[GenericError, FinalizationVoting] =
    Right(copy(valid = valid ++ endorserIdxs, endorsements = endorsements ++ endorserSigs))

  def nonEmpty: Boolean = valid.nonEmpty || conflict.nonEmpty

  def conflictingEndorsers: Set[GeneratorIndex] = conflict.map(_.endorserIndex).toSet

  override def toString: String =
    s"Voting(v=[${valid.mkString(",")}], h=$finalizedHeight, c=[${conflict.mkString(", ")}], s=$endorsements)"
}

object FinalizationVoting {
  def combine(old: Option[FinalizationVoting], recent: Option[FinalizationVoting]): Option[FinalizationVoting] =
    (old, recent) match {
      case (r, None)                 => r
      case (None, r)                 => r
      case (Some(old), Some(recent)) => Some(FinalizationVoting.combine(old, recent))
    }

  def combine(old: FinalizationVoting, recent: FinalizationVoting): FinalizationVoting =
    recent.copy(conflict = old.conflict ++ recent.conflict)

  def isFinalized(endorsedBalance: BigInt, totalBalance: BigInt): Boolean = {
    // Same as: endorsedBalance >= totalBalance * 2/3
    // But solves a fraction issue:
    //  endorsed=7, total=11, required=7.(3), 7 < 7.(3) - not finalized with BigDecimal, finalized with BigInt (drops fraction part)
    //  endorsed * 3=21, total * 2=22, 21 < 22 - not finalized
    endorsedBalance * 3 >= totalBalance * 2
  }
}
