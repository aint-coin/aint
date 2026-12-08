package com.aintcoin

import com.aintcoin.test.*
import com.typesafe.config.{ConfigFactory, ConfigParseOptions}

import java.nio.file.{Files, Path, Paths}
import scala.jdk.CollectionConverters.*

/** `node/aint-sample.conf` ships in the deb, the tgz and the release assets, and operators start their node from it, so a syntax error in it stops every new node at startup: the node only logs "Couldn't read /etc/aint/aint.conf" and exits. Hence the checks below.
  */
class SampleConfigSpec extends FreeSpec {
  private val sampleRelativePath = "node/aint-sample.conf"

  private def sample: Path = {
    @annotation.tailrec
    def loop(dir: Path): Path =
      if (Files.isRegularFile(dir.resolve(sampleRelativePath))) dir.resolve(sampleRelativePath)
      else
        Option(dir.getParent) match {
          case Some(parent) => loop(parent)
          case None         => throw new IllegalStateException(s"$sampleRelativePath not found above ${Paths.get("").toAbsolutePath}")
        }

    loop(Paths.get("").toAbsolutePath)
  }

  // Same call as Application.loadApplicationConfig, minus the parts that have to run on the real node (forceStopApplication, system properties).
  private def config = ConfigFactory.parseFile(sample.toFile, ConfigParseOptions.defaults().setAllowMissing(false)).resolve()

  "node/aint-sample.conf" - {
    "parses" in {
      noException should be thrownBy config
    }

    "pre-activates exactly the features it lists as supported" in {
      val preActivated = config.getObject("aint.blockchain.custom.functionality.pre-activated-features").unwrapped().asScala.keySet.map(_.toInt)
      val supported    = config.getIntList("aint.features.supported").asScala.map(_.toInt)
      supported.toSet shouldBe preActivated
    }
  }
}
