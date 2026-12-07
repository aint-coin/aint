package com.aintcoin.lang

import com.aintcoin.lang.v1.BaseGlobal

package object hacks {
  private[lang] val Global: BaseGlobal = com.aintcoin.lang.Global // Hack for IDEA
}
