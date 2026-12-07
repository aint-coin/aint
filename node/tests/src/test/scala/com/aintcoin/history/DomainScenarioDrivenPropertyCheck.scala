package com.aintcoin.history

import com.aintcoin.db.WithDomain
import com.aintcoin.settings.AintSettings
import org.scalacheck.Gen
import org.scalatest.Suite
import org.scalatestplus.scalacheck.{ScalaCheckDrivenPropertyChecks as GeneratorDrivenPropertyChecks}

trait DomainScenarioDrivenPropertyCheck extends WithDomain { suite: Suite & GeneratorDrivenPropertyChecks =>
  def scenario[S](gen: Gen[S], bs: AintSettings = DefaultAintSettings)(assertion: (Domain, S) => Any): Any =
    forAll(gen) { s =>
      withDomain(bs) { domain =>
        assertion(domain, s)
      }
    }
}
