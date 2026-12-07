package com.aintcoin.lang.contract.meta
import com.aintcoin.lang.v1.compiler.Types.FINAL

case class ParsedMeta(
    version: Int,
    callableFuncTypes: Option[List[List[FINAL]]]
)

case class FunctionSignatures(
    version: Int,
    argsWithFuncName: Map[String, List[(String, FINAL)]]
)
