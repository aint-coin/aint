package com.aintcoin.lang.compiler
import com.aintcoin.lang.directives.values.V6
import com.aintcoin.lang.v1.compiler.TestCompiler
import com.aintcoin.test.PropSpec

class FreeCallTest extends PropSpec {
  property("incorrect result type") {
    intercept[Exception](TestCompiler(V6).compileFreeCall("true")).getMessage shouldBe "Compilation failed: [" +
      "FreeCall needs to return " +
      "(List[BinaryEntry|BooleanEntry|Burn|DeleteEntry|IntegerEntry|Issue|Lease|LeaseCancel|Reissue|ScriptTransfer|SponsorFee|StringEntry], Any)" +
      "|" +
      "List[BinaryEntry|BooleanEntry|Burn|DeleteEntry|IntegerEntry|Issue|Lease|LeaseCancel|Reissue|ScriptTransfer|SponsorFee|StringEntry], but got 'Boolean' in 0-0" +
      "]"
  }
}
