package com.aintcoin.transaction.validation.impl

import cats.data.ValidatedNel
import cats.syntax.either.*
import com.aintcoin.common.state.ByteStr
import com.aintcoin.crypto
import com.aintcoin.lang.ValidationError
import com.aintcoin.transaction.TxValidationError.GenericError
import com.aintcoin.transaction.lease.LeaseCancelTransaction
import com.aintcoin.transaction.validation.TxValidator

object LeaseCancelTxValidator extends TxValidator[LeaseCancelTransaction] {
  override def validate(tx: LeaseCancelTransaction): ValidatedNel[ValidationError, LeaseCancelTransaction] = {
    import tx.*
    V.seq(tx)(
      checkLeaseId(leaseId).toValidatedNel
    )
  }

  def checkLeaseId(leaseId: ByteStr): Either[GenericError, Unit] =
    Either.cond(
      leaseId.arr.length == crypto.DigestLength,
      (),
      GenericError(s"Lease id=$leaseId has invalid length = ${leaseId.arr.length} byte(s) while expecting ${crypto.DigestLength}")
    )
}
