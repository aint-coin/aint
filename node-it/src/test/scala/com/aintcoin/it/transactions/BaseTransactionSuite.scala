package com.aintcoin.it.transactions

import com.aintcoin.it.*
import org.scalatest.*

trait BaseTransactionSuiteLike extends IntegrationSuiteWithThreeAddresses with NodesFromDocker {
  this: TestSuite & Nodes =>

}

abstract class BaseTransactionSuite extends funsuite.AnyFunSuite with BaseTransactionSuiteLike
