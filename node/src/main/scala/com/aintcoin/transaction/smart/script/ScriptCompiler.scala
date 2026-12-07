package com.aintcoin.transaction.smart.script

import com.aintcoin.lang.directives.values.*
import com.aintcoin.lang.script.ContractScript.ContractScriptImpl
import com.aintcoin.lang.script.Script
import com.aintcoin.lang.script.v1.ExprScript.ExprScriptImpl
import com.aintcoin.lang.v1.estimator.ScriptEstimator
import com.aintcoin.lang.{API, CompileResult}

object ScriptCompiler {
  @deprecated("use ScriptCompiler.compile instead", "1.0")
  def apply(
      scriptText: String,
      isAssetScript: Boolean,
      estimator: ScriptEstimator
  ): Either[String, (Script, Long)] = {
    val script = if (!isAssetScript || scriptText.contains("SCRIPT_TYPE")) scriptText else s"{-# SCRIPT_TYPE ASSET #-}\n$scriptText"
    compile(script, estimator)
  }

  def compile(
      scriptText: String,
      estimator: ScriptEstimator,
      libraries: Map[String, String] = Map(),
      defaultStdLib: => StdLibVersion = StdLibVersion.VersionDic.default
  ): Either[String, (Script, Long)] =
    API.compile(scriptText, estimator, libraries = libraries, defaultStdLib = defaultStdLib).map {
      case CompileResult.Expression(v, _, complexity, expr, _, isFreeCall) => (ExprScriptImpl(v, isFreeCall, expr), complexity)
      case CompileResult.Library(v, _, complexity, expr)                   => (ExprScriptImpl(v, isFreeCall = false, expr), complexity)
      case CompileResult.DApp(v, r, _, _)                                  => (ContractScriptImpl(v, r.dApp), r.verifierComplexity)
    }
}
