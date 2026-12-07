package com.aintcoin.lang.parser

import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.lang.directives.values.*
import com.aintcoin.lang.utils.getDecompilerContext
import com.aintcoin.lang.v1.compiler.{Decompiler, TestCompiler}
import com.aintcoin.test.PropSpec

class TupleTypeCommentsTest extends PropSpec {
  property("allowed comments between definitions of tuple types") {
    val expr = TestCompiler(V6)
      .compile(
        """
          | func f(
          |   a: (                # comment
          |                       # comment
          |     Int,              # comment
          |                       # comment
          |     String,           # comment
          |                       # comment
          |     (                 # comment
          |                       # comment
          |       List[(          # comment
          |                       # comment
          |         List[String], # comment
          |                       # comment
          |         (             # comment
          |                       # comment
          |           Address,    # comment
          |                       # comment
          |           Boolean     # comment
          |                       # comment
          |         )             # comment
          |                       # comment
          |       )],             # comment
          |                       # comment
          |       Int             # comment
          |                       # comment
          |     )                 # comment
          |   )                   # comment
          | ) = []
        """.stripMargin
      )
      .explicitGet()
    Decompiler(expr, getDecompilerContext(V6, DApp)).trim shouldBe "func f (a) = nil"
  }
}
