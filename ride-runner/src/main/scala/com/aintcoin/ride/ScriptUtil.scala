package com.aintcoin.ride

import com.aintcoin.common.utils.Base64
import com.aintcoin.common.utils.EitherExt2.explicitGet
import com.aintcoin.lang.API
import com.aintcoin.lang.script.Script
import com.aintcoin.lang.v1.estimator.v3.ScriptEstimatorV3

object ScriptUtil {
  def from(src: String, libraries: Map[String, String] = Map.empty): Script =
    API
      .compile(
        input = src,
        estimator = ScriptEstimatorV3.latest,
        libraries = libraries
      )
      .flatMap(x => Script.fromBase64String(Base64.encode(x.bytes)))
      .explicitGet()
}
