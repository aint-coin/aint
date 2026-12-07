package com.aintcoin.lang.evaluator.tuple

import com.aintcoin.lang.directives.values.{StdLibVersion, V6}
import com.aintcoin.lang.evaluator.EvaluatorSpec
import com.aintcoin.lang.v1.ContractLimits
import com.aintcoin.lang.v1.compiler.Terms.CONST_LONG

class TupleSizeTest extends EvaluatorSpec {
  implicit val startVersion: StdLibVersion = V6

  property("tuple size") {
    (ContractLimits.MinTupleSize to ContractLimits.MaxTupleSize)
      .foreach(size => eval(s"(${(1 to size).mkString(",")}).size()") shouldBe Right(CONST_LONG(size)))
  }
}
