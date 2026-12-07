package com.aintcoin.transaction.validation.impl

import cats.data.Validated
import com.aintcoin.account.Alias
import com.aintcoin.transaction.CreateAliasTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}

object CreateAliasTxValidator extends TxValidator[CreateAliasTransaction] {
  override def validate(tx: CreateAliasTransaction): ValidatedV[CreateAliasTransaction] = {
    import tx.*
    V.seq(tx)(
      Validated.fromEither(Alias.createWithChainId(aliasName, chainId, Some(chainId))).toValidatedNel.map((_: Alias) => tx)
    )
  }
}
