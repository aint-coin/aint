package com.aintcoin.lagonaki.unit

import com.aintcoin.account.{KeyPair, PublicKey}
import com.aintcoin.block.serialization.MicroBlockSerializer
import com.aintcoin.block.{Block, BlockEndorsement, FinalizationVoting, MicroBlock}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.common.utils.Base64
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.crypto.DigestLength
import com.aintcoin.crypto.bls.{BlsKeyPair, BlsSignature}
import com.aintcoin.mining.Miner
import com.wavesplatform.protobuf.block.{PBFinalizationVotings, PBMicroBlocks, SignedMicroBlock}
import com.wavesplatform.protobuf.transaction.{PBSignedTransaction, PBTransactions}
import com.wavesplatform.protobuf.utils.PBUtils
import com.aintcoin.state.{GeneratorIndex, GenesisBlockHeight, Height}
import com.aintcoin.test.*
import com.aintcoin.transaction.*
import com.aintcoin.transaction.Asset.{IssuedAsset, Waves}
import com.aintcoin.transaction.transfer.*

import scala.util.Random

class MicroBlockSpecification extends FunSuite {

  private val prevResBlockSig  = ByteStr(Array.fill(Block.BlockIdLength)(Random.nextInt(100).toByte))
  private val totalResBlockSig = ByteStr(Array.fill(Block.BlockIdLength)(Random.nextInt(100).toByte))
  private val stateHash        = ByteStr.fill(DigestLength)(Random.nextInt(100).toByte)
  private val reference        = Array.fill(Block.BlockIdLength)(Random.nextInt(100).toByte)
  private val sender           = KeyPair(reference.dropRight(2))
  private val gen              = KeyPair(reference)

  test("MicroBlock with txs bytes/parse roundtrip, without finalizationVoting") {

    val ts = System.currentTimeMillis() - 5000
    val tr: TransferTransaction =
      TxHelpers.transfer(from = sender, to = gen.toAddress, amount = 5, asset = Waves, fee = 2, feeAsset = Waves, attachment = ByteStr.empty, timestamp = ts + 1, version = 1.toByte)
    val assetId = IssuedAsset(ByteStr(Array.fill(AssetIdLength)(Random.nextInt(100).toByte)))
    val tr2: TransferTransaction =
      TxHelpers.transfer(from = sender, to = gen.toAddress, amount = 5, asset = assetId, fee = 2, feeAsset = Waves, attachment = ByteStr.empty, timestamp = ts + 2, version = 1.toByte)

    val transactions = Seq(tr, tr2)

    val microBlock  = MicroBlock.buildAndSign(3.toByte, sender, transactions, prevResBlockSig, totalResBlockSig, Some(stateHash), None).explicitGet()
    val parsedBlock = MicroBlock.parseBytes(MicroBlockSerializer.toBytes(microBlock)).get

    assert(microBlock.signaturesValid().isRight)
    assert(parsedBlock.signaturesValid().isRight)

    assert(microBlock.signature == parsedBlock.signature)
    assert(microBlock.sender == parsedBlock.sender)
    assert(microBlock.totalResBlockSig == parsedBlock.totalResBlockSig)
    assert(microBlock.reference == parsedBlock.reference)
    assert(microBlock.transactionData == parsedBlock.transactionData)
    assert(microBlock.stateHash == parsedBlock.stateHash)
    assert(microBlock == parsedBlock)
  }

  test("MicroBlock with txs bytes/parse roundtrip, with finalizationVoting") {
    val ts = System.currentTimeMillis() - 5000
    val tr: TransferTransaction =
      TxHelpers.transfer(from = sender, to = gen.toAddress, amount = 5, asset = Waves, fee = 2, feeAsset = Waves, attachment = ByteStr.empty, timestamp = ts + 1, version = 1.toByte)
    val assetId = IssuedAsset(ByteStr(Array.fill(AssetIdLength)(Random.nextInt(100).toByte)))
    val tr2: TransferTransaction =
      TxHelpers.transfer(from = sender, to = gen.toAddress, amount = 5, asset = assetId, fee = 2, feeAsset = Waves, attachment = ByteStr.empty, timestamp = ts + 2, version = 1.toByte)

    val transactions = Seq(tr, tr2)

    val endorsements = Seq(BlsSignature(Array.fill(BlsSignature.SizeInBytes)(1.toByte)).explicitGet())

    val finalizedHeight = Height(5)
    val finalizedId     = ByteStr(Array.fill(Block.BlockIdLength)(2.toByte))
    val endorsedId      = ByteStr(Array.fill(Block.BlockIdLength)(3.toByte))
    val blsEndorser     = BlsKeyPair(TxHelpers.signer(7).privateKey)
    val conflictEndorsements: IndexedSeq[BlockEndorsement] =
      IndexedSeq(BlockEndorsement.signed(blsEndorser, GeneratorIndex(7), finalizedId, finalizedHeight, endorsedId))

    val finalizationVoting = Some(
      FinalizationVoting(
        valid = Seq(GeneratorIndex(1), GeneratorIndex(2), GeneratorIndex(3)),
        finalizedHeight = finalizedHeight,
        endorsements = endorsements,
        conflict = conflictEndorsements
      )
    )

    val microBlock =
      MicroBlock.buildAndSign(3.toByte, sender, transactions, prevResBlockSig, totalResBlockSig, Some(stateHash), finalizationVoting).explicitGet()
    val totalBlockId       = ByteStr(Array.fill(Block.BlockIdLength)(1.toByte))
    val signedMicroBlockPb = PBMicroBlocks.protobuf(microBlock, totalBlockId)
    val parsedBlock        = PBMicroBlocks.vanilla(SignedMicroBlock.parseFrom(signedMicroBlockPb.toByteArray)).get.microblock

    assert(microBlock.signaturesValid().isRight)
    assert(parsedBlock.signaturesValid().isRight)

    assert(microBlock.signature == parsedBlock.signature)
    assert(microBlock.sender == parsedBlock.sender)
    assert(microBlock.totalResBlockSig == parsedBlock.totalResBlockSig)
    assert(microBlock.reference == parsedBlock.reference)
    assert(microBlock.transactionData == parsedBlock.transactionData)
    assert(microBlock.stateHash == parsedBlock.stateHash)
    assert(microBlock.finalizationVoting == parsedBlock.finalizationVoting)
    assert(microBlock == parsedBlock)
  }


  test("MicroBlock cannot be created with zero transactions") {
    val transactions       = Seq.empty[TransferTransaction]
    val eitherBlockOrError = MicroBlock.buildAndSign(3.toByte, sender, transactions, prevResBlockSig, totalResBlockSig, None, None)

    eitherBlockOrError should produce("cannot create empty MicroBlock")
  }

  test("MicroBlock cannot contain more than Miner.MaxTransactionsPerMicroblock") {
    val transaction =
      TxHelpers.transfer(from = sender, to = gen.toAddress, amount = 5, asset = Waves, fee = 1000, feeAsset = Waves, attachment = ByteStr.empty, timestamp = System.currentTimeMillis(), version = 1.toByte)
    val transactions = Seq.fill(Miner.MaxTransactionsPerMicroblock + 1)(transaction)

    val eitherBlockOrError = MicroBlock.buildAndSign(3.toByte, sender, transactions, prevResBlockSig, totalResBlockSig, None, None)
    eitherBlockOrError should produce("too many txs in MicroBlock")
  }
}
