package com.aintcoin.utils

import cats.Id
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.directives.DirectiveSet
import com.aintcoin.lang.directives.values.V3
import com.aintcoin.lang.utils.*
import com.aintcoin.lang.v1.compiler.Terms.{FUNCTION_CALL, TRUE}
import com.aintcoin.lang.v1.compiler.Types.BOOLEAN
import com.aintcoin.lang.v1.evaluator.ctx.{EvaluationContext, UserFunction}
import com.aintcoin.lang.v1.traits.Environment
import com.aintcoin.state.diffs.smart.predef.chainId
import com.aintcoin.test.FreeSpec
import com.aintcoin.transaction.smart.AintEnvironment
import monix.eval.Coeval

class UtilsSpecification extends FreeSpec {
  private val environment = AintEnvironment(chainId, Coeval(???), null, EmptyBlockchain, null, DirectiveSet.contractDirectiveSet, ByteStr.empty)

  "estimate()" - {
    "handles functions that depend on each other" in {
      val callee = UserFunction[Environment]("callee", 0, BOOLEAN)(TRUE)
      val caller = UserFunction[Environment]("caller", 0, BOOLEAN)(FUNCTION_CALL(callee.header, List.empty))
      val ctx = EvaluationContext.build[Id, Environment](
        environment,
        typeDefs = Map.empty,
        letDefs = Map.empty,
        functions = Seq(caller, callee)
      )
      estimate(V3, ctx).size shouldBe 2
    }
  }
}
