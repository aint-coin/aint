package com.aintcoin.transaction

import cats.data.ValidatedNel
import com.aintcoin.lang.ValidationError

package object validation {
  type ValidatedV[A] = ValidatedNel[ValidationError, A]
  type ValidatedNV   = ValidatedV[Unit]
}
