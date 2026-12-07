package com.aintcoin.transaction.validation.impl

import com.aintcoin.lang.script.v1.ExprScript
import com.aintcoin.transaction.TxValidationError.GenericError
import com.aintcoin.transaction.assets.IssueTransaction
import com.aintcoin.transaction.validation.{TxValidator, ValidatedV}
import com.aintcoin.transaction.TxVersion

object IssueTxValidator extends TxValidator[IssueTransaction] {
  override def validate(tx: IssueTransaction): ValidatedV[IssueTransaction] = {

    import tx.*
    V.seq(tx)(
      V.assetName(tx.name),
      V.assetDescription(tx.description),
      V.cond(version > TxVersion.V1 || script.isEmpty, GenericError("Script not supported")),
      V.cond(script.forall(_.isInstanceOf[ExprScript]), GenericError(s"Asset can only be assigned with Expression script, not Contract"))
    )
  }
}
