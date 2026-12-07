package com.aintcoin

import com.google.common.primitives.Ints
import com.aintcoin.block.Block
import com.aintcoin.database.{DBExt, KeyTag, Keys, loadBlock, writeTransaction}
import com.aintcoin.db.WithDomain
import com.aintcoin.history.Domain
import com.wavesplatform.protobuf.block.PBBlocks
import com.aintcoin.state.{Height, TxMeta, TxNum}
import com.aintcoin.test.*
import com.aintcoin.transaction.TxHelpers

import java.io.ByteArrayOutputStream

class ExporterSpec extends FreeSpec with WithDomain with MixedChain {
  private def lengthPrefixed(records: Seq[Array[Byte]]): Array[Byte] =
    records.flatMap(r => Ints.toByteArray(r.length) ++ r).toArray

  private def storedSnapshots(d: Domain, height: Int): Seq[Array[Byte]] = {
    val records = Seq.newBuilder[Array[Byte]]
    val prefix  = KeyTag.NthTransactionStateSnapshotAtHeight.prefixBytes ++ Ints.toByteArray(height)
    d.rdb.db.iterateOver(prefix, Some(d.rdb.txSnapshotHandle.handle))(e => records += e.getValue)
    records.result()
  }

  "exports every persisted block after genesis" - {
    "as length-prefixed block bytes" in withMixedChain { d =>
      val height = d.rocksDBWriter.height
      val out    = new ByteArrayOutputStream()

      Exporter.exportBlocks(d.rdb, height, legacy = true, out, None)

      val blocks = (2 to height).map(h => loadBlock(Height(h), d.rdb).get)
      blocks.map(_.header.version) should contain allOf (Block.NgBlockVersion, Block.ProtoBlockVersion)
      out.toByteArray shouldBe lengthPrefixed(blocks.map(_.bytes()))
    }

    "as length-prefixed protobuf blocks without chain id in the protobuf format" in withMixedChain { d =>
      val height = d.rocksDBWriter.height
      val out    = new ByteArrayOutputStream()

      Exporter.exportBlocks(d.rdb, height, legacy = false, out, None)

      val expected = (2 to height).map(h => PBBlocks.clearChainId(PBBlocks.protobuf(loadBlock(Height(h), d.rdb).get)).toByteArray)
      out.toByteArray shouldBe lengthPrefixed(expected)
    }

    "with each block's stored transaction snapshots" in withMixedChain { d =>
      val height    = d.rocksDBWriter.height
      val snapshots = new ByteArrayOutputStream()

      Exporter.exportBlocks(d.rdb, height, legacy = true, new ByteArrayOutputStream(), Some(snapshots))

      val expected = (2 to height).map(h => lengthPrefixed(storedSnapshots(d, h)))
      snapshots.toByteArray shouldBe lengthPrefixed(expected)
    }
  }
}
