package com.aintcoin.network

import com.aintcoin.block.{Block, MicroBlock}
import com.aintcoin.common.state.ByteStr
import com.aintcoin.common.utils.EitherExt2.*
import com.aintcoin.crypto
import com.aintcoin.test.*
import com.aintcoin.transaction.TxHelpers

class MicroBlockResponseSpec extends FreeSpec {
  "Signature is valid" in {
    val generator = TxHelpers.defaultSigner
    val microBlock = MicroBlock
      .buildAndSign(
        version = Block.ProtoBlockVersion,
        generator = generator,
        transactionData = Seq(TxHelpers.transfer(from = generator, to = TxHelpers.secondAddress)),
        reference = ByteStr(new Array[Byte](Block.referenceLength(Block.ProtoBlockVersion))),
        totalResBlockSig = ByteStr(new Array[Byte](crypto.SignatureLength)),
        stateHash = None,
        finalizationVoting = None
      )
      .explicitGet()

    val parsedMicroBlock = PBMicroBlockSpec
      .deserializeData(PBMicroBlockSpec.serializeData(MicroBlockResponse(microBlock, microBlock.totalResBlockSig)))
      .get
      .microblock

    parsedMicroBlock.sender shouldBe generator.publicKey
    parsedMicroBlock.signatureValid() shouldBe true
  }
}
