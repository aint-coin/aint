package com.aintcoin.transaction.validation.impl

import cats.syntax.validated.*
import com.aintcoin.transaction.TxValidationError.NegativeMinFee
import com.aintcoin.transaction.assets.SponsorFeeTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}

object SponsorFeeTxValidator extends TxValidator[SponsorFeeTransaction] {
  override def validate(tx: SponsorFeeTransaction): ValidatedV[SponsorFeeTransaction] = tx.validNel

  def checkMinSponsoredAssetFee(minSponsoredAssetFee: Option[Long]): Either[NegativeMinFee, Unit] =
    Either.cond(minSponsoredAssetFee.forall(_ > 0), (), NegativeMinFee(minSponsoredAssetFee.get, "asset"))
}
