package com.aintcoin.lang.v1.evaluator.ctx.impl

import cats.syntax.either.*
import cats.syntax.semigroup.*
import cats.syntax.traverse.*
import cats.{Id, Monad}
import com.aintcoin.common.merkle.Merkle.createRoot
import com.aintcoin.common.state.ByteStr
import com.aintcoin.lang.*
import com.aintcoin.lang.directives.values.*
import com.aintcoin.lang.v1.compiler.Terms.*
import com.aintcoin.lang.v1.compiler.Types.*
import com.aintcoin.lang.v1.compiler.CompilerContext
import com.aintcoin.lang.v1.evaluator.Contextful.NoContext
import com.aintcoin.lang.v1.evaluator.FunctionIds.*
import com.aintcoin.lang.v1.evaluator.ctx.{BaseFunction, EvaluationContext, NativeFunction}
import com.aintcoin.lang.v1.{BaseGlobal, CTX}

import scala.collection.mutable
import scala.util.Try

object CryptoContext {

  def build(global: BaseGlobal, version: StdLibVersion, fixEcrecover: Boolean): CTX[NoContext] =
    ctxCache.getOrElse(
      (global, version, fixEcrecover),
      ctxCache.synchronized {
        ctxCache.getOrElseUpdate((global, version, fixEcrecover), buildNew(global, version))
      }
    )

  private val ctxCache = mutable.HashMap.empty[(BaseGlobal, StdLibVersion, Boolean), CTX[NoContext]]

  private def buildNew(global: BaseGlobal, version: StdLibVersion): CTX[NoContext] = {
    def functionFamily(
        startId: Short,
        nameByLimit: Int => String,
        costByLimit: List[(Int, Int)],
        returnType: TYPE,
        args: (String, TYPE)*
    )(body: (Int, List[EVALUATED]) => Either[ExecutionError, EVALUATED]): Array[BaseFunction[NoContext]] =
      costByLimit.mapWithIndex { case ((limit, cost), i) =>
        val name = nameByLimit(limit)
        val id   = (startId + i).toShort
        NativeFunction[NoContext](name, cost, id, returnType, args*)(args => body(limit, args))
      }.toArray

    def hashFunction(name: String, internalName: Short, cost: Long)(h: Array[Byte] => Array[Byte]): BaseFunction[NoContext] =
      NativeFunction(name, cost, internalName, BYTESTR, ("bytes", BYTESTR)) {
        case CONST_BYTESTR(m) :: Nil => CONST_BYTESTR(ByteStr(h(m.arr)))
        case xs                      => notImplemented[Id, EVALUATED](s"$name(bytes: ByteVector)", xs)
      }

    val keccak256F: BaseFunction[NoContext] = {
      val complexity =
        if (version < V4) 10
        else if (version < V6) 200
        else 195
      hashFunction("keccak256", KECCAK256, complexity)(global.keccak256)
    }

    val blake2b256F: BaseFunction[NoContext] = {
      val complexity =
        if (version < V4) 10
        else if (version < V6) 200
        else 136
      hashFunction("blake2b256", BLAKE256, complexity)(global.blake2b256)
    }

    val sha256F: BaseFunction[NoContext] = {
      val complexity = {
        if (version < V4) 10
        else if (version < V6) 200
        else if (version < V9) 118
        else 36
      }
      hashFunction("sha256", SHA256, complexity)(global.sha256)
    }

    def hashLimFunction(
        name: String,
        startId: Short,
        costByLimit: List[(Int, Int)]
    )(hash: Array[Byte] => Array[Byte]): Array[BaseFunction[NoContext]] =
      functionFamily(
        startId,
        limit => s"${name}_${limit}Kb",
        costByLimit,
        BYTESTR,
        ("bytes", BYTESTR)
      ) {
        case (limit, CONST_BYTESTR(msg) :: Nil) =>
          if (msg.size <= limit * 1024)
            CONST_BYTESTR(ByteStr(hash(msg.arr)))
          else
            Left(s"Invalid message size = ${msg.size} bytes, must be not greater than $limit KB")
        case (limit, xs) =>
          notImplemented[Id, EVALUATED](s"${name}_${limit}Kb(bytes: ByteVector)", xs)
      }

    def keccak256F_lim: Array[BaseFunction[NoContext]] =
      hashLimFunction(
        "keccak256",
        KECCAK256_LIM,
        if (version >= V6)
          List(
            (16, 20),
            (32, 39),
            (64, 74),
            (128, 147)
          )
        else
          List(
            (16, 10),
            (32, 25),
            (64, 50),
            (128, 100)
          )
      )(global.keccak256)

    val blake2b256F_lim: Array[BaseFunction[NoContext]] =
      hashLimFunction(
        "blake2b256",
        BLAKE256_LIM,
        if (version >= V6)
          List(
            (16, 13),
            (32, 29),
            (64, 58),
            (128, 115)
          )
        else
          List(
            (16, 10),
            (32, 25),
            (64, 50),
            (128, 100)
          )
      )(global.blake2b256)

    val sha256F_lim: Array[BaseFunction[NoContext]] =
      hashLimFunction(
        "sha256",
        SHA256_LIM,
        if (version >= V9)
          List(
            (16, 5),
            (32, 9),
            (64, 17),
            (128, 32)
          )
        else if (version >= V6)
          List(
            (16, 12),
            (32, 23),
            (64, 47),
            (128, 93)
          )
        else
          List(
            (16, 10),
            (32, 25),
            (64, 50),
            (128, 100)
          )
      )(global.sha256)

    val sigVerifyL: Array[BaseFunction[NoContext]] =
      functionFamily(
        SIGVERIFY_LIM,
        limit => s"sigVerify_${limit}Kb",
        if (version >= V6)
          List(
            (8, 43),
            (16, 50),
            (32, 64),
            (64, 93),
            (128, 150)
          )
        else
          List(
            (8, 47),
            (16, 57),
            (32, 70),
            (64, 102),
            (128, 172)
          ),
        BOOLEAN,
        ("message", BYTESTR),
        ("sig", BYTESTR),
        ("pub", BYTESTR)
      ) {
        case (limit, CONST_BYTESTR(msg) :: CONST_BYTESTR(sig) :: CONST_BYTESTR(pub) :: Nil) =>
          Either.cond(
            msg.size <= limit * 1024,
            CONST_BOOLEAN(global.curve25519verify(msg.arr, sig.arr, pub.arr)),
            s"Invalid message size = ${msg.size} bytes, must be not greater than $limit KB"
          )
        case (limit, xs) =>
          notImplemented[Id, EVALUATED](s"sigVerify_${limit}Kb(message: ByteVector, sig: ByteVector, pub: ByteVector)", xs)
      }

    def sigVerifyF(contextVer: StdLibVersion): BaseFunction[NoContext] = {
      val lim = global.MaxByteStrSizeForVerifyFuncs
      val complexity =
        if (version < V4)
          100
        else if (version < V6)
          200
        else
          180
      NativeFunction("sigVerify", complexity, SIGVERIFY, BOOLEAN, ("message", BYTESTR), ("sig", BYTESTR), ("pub", BYTESTR)) {
        case CONST_BYTESTR(msg) :: CONST_BYTESTR(_) :: CONST_BYTESTR(_) :: Nil if contextVer == V3 && msg.size > lim =>
          Left(s"Invalid message size = ${msg.size} bytes, must be not greater than ${lim / 1024} KB")
        case CONST_BYTESTR(msg) :: CONST_BYTESTR(sig) :: CONST_BYTESTR(pub) :: Nil =>
          Right(CONST_BOOLEAN(global.curve25519verify(msg.arr, sig.arr, pub.arr)))
        case xs => notImplemented[Id, EVALUATED](s"sigVerify(message: ByteVector, sig: ByteVector, pub: ByteVector)", xs)
      }
    }

    def toBase58StringF: BaseFunction[NoContext] =
      NativeFunction(
        "toBase58String",
        Map(V1 -> 10L, V2 -> 10L, V3 -> 10L, V4 -> 3L),
        TOBASE58,
        STRING,
        ("bytes", BYTESTR)
      ) {
        case CONST_BYTESTR(bytes) :: Nil =>
          global.base58Encode(bytes.arr).leftMap(CommonError(_)).flatMap(CONST_STRING(_, reduceLimit = version >= V4))
        case xs => notImplemented[Id, EVALUATED]("toBase58String(bytes: ByteVector)", xs)
      }

    def fromBase58StringF: BaseFunction[NoContext] =
      NativeFunction(
        "fromBase58String",
        Map(V1 -> 10L, V2 -> 10L, V3 -> 10L, V4 -> 1L),
        FROMBASE58,
        BYTESTR,
        ("str", STRING)
      ) {
        case CONST_STRING(str: String) :: Nil =>
          global.base58Decode(str, global.MaxBase58String).leftMap(CommonError(_)).flatMap(x => CONST_BYTESTR(ByteStr(x)))
        case xs => notImplemented[Id, EVALUATED]("fromBase58String(str: String)", xs)
      }

    def toBase64StringF(
        name: String,
        complexities: Map[StdLibVersion, Long],
        id: Short,
        limit: Int = global.MaxBase64Bytes
    ): BaseFunction[NoContext] =
      NativeFunction(name, complexities, id, STRING, ("bytes", BYTESTR)) {
        case CONST_BYTESTR(bytes) :: Nil =>
          global.base64Encode(bytes.arr, limit).leftMap(CommonError(_)).flatMap(CONST_STRING(_, reduceLimit = version >= V4))
        case xs => notImplemented[Id, EVALUATED]("toBase64String(bytes: ByteVector)", xs)
      }

    val toBase64String    = toBase64StringF("toBase64String", Map(V1 -> 10L, V4 -> 35L, V9 -> 3L), TOBASE64)
    val toBase64String_1C = toBase64StringF("toBase64String_1C", Map(V9 -> 1L), TOBASE64_1C, 1024)

    def fromBase64StringF(
        name: String,
        complexities: Map[StdLibVersion, Long],
        functionId: Short,
        inputSizeLimit: Int = global.MaxBase64String,
        resultSizeLimit: Option[Int] = None
    ): BaseFunction[NoContext] =
      NativeFunction(
        name,
        complexities,
        functionId,
        BYTESTR,
        ("str", STRING)
      ) {
        case CONST_STRING(str: String) :: Nil =>
          for {
            bs <- global.base64Decode(str, inputSizeLimit).leftMap(CommonError(_))
            _ <- resultSizeLimit
              .toLeft(())
              .leftFlatMap { limit =>
                Either.raiseWhen(bs.length > limit)(s"byte vector length ${bs.length} exceeds limit $limit")
              }
              .leftMap(CommonError(_))
            cbs <- CONST_BYTESTR(ByteStr(bs))
          } yield cbs
        case xs => notImplemented[Id, EVALUATED](s"$name(str: String)", xs)
      }

    val fromBase64String    = fromBase64StringF("fromBase64String", Map(V1 -> 10L, V4 -> 40L, V9 -> 12L), FROMBASE64)
    val fromBase64String_1C = fromBase64StringF("fromBase64String_1C", Map(V9 -> 1L), FROMBASE64_1C, global.MaxBase64String_1C, Some(1024))

    val checkMerkleProofF: BaseFunction[NoContext] =
      NativeFunction(
        "checkMerkleProof",
        30,
        CHECK_MERKLE_PROOF,
        BOOLEAN,
        ("merkleRoot", BYTESTR),
        ("merkleProof", BYTESTR),
        ("valueBytes", BYTESTR)
      ) {
        case CONST_BYTESTR(root) :: CONST_BYTESTR(proof) :: CONST_BYTESTR(value) :: Nil =>
          Right(CONST_BOOLEAN(global.merkleVerify(root.arr, proof.arr, value.arr)))
        case xs => notImplemented[Id, EVALUATED](s"checkMerkleProof(merkleRoot: ByteVector, merkleProof: ByteVector, valueBytes: ByteVector)", xs)
      }

    val createMerkleRootF: BaseFunction[NoContext] =
      NativeFunction(
        "createMerkleRoot",
        Map(V4 -> 30L, V9 -> 3L),
        CREATE_MERKLE_ROOT,
        BYTESTR,
        ("merkleProof", LIST(BYTESTR)),
        ("valueBytes", BYTESTR),
        ("index", LONG)
      ) {
        case xs @ ARR(proof) :: CONST_BYTESTR(value) :: CONST_LONG(index) :: Nil =>
          val sizeCheckedProofs = proof.collect { case bs @ CONST_BYTESTR(v) if v.size == 32 => bs }
          if (value.size == 32 && proof.length <= 16 && sizeCheckedProofs.size == proof.size) {
            Try(createRoot(value.arr, Math.toIntExact(index), sizeCheckedProofs.reverse.map(_.bs.arr))).toEither
              .leftMap(e => ThrownError(if (e.getMessage != null) e.getMessage else "error"))
              .flatMap(r => CONST_BYTESTR(ByteStr(r)))
          } else {
            notImplemented[Id, EVALUATED](s"createMerkleRoot(merkleProof: ByteVector, valueBytes: ByteVector, index: Int)", xs)
          }
        case xs => notImplemented[Id, EVALUATED](s"createMerkleRoot(merkleProof: ByteVector, valueBytes: ByteVector, index: Int)", xs)
      }

    def toBase16StringF(name: String, complexities: Map[StdLibVersion, Long], id: Short, limit: Option[Int]): BaseFunction[NoContext] =
      NativeFunction(name, complexities, id, STRING, ("bytes", BYTESTR)) {
        case CONST_BYTESTR(bytes) :: Nil => global.base16Encode(bytes.arr, limit).leftMap(CommonError(_)).flatMap(CONST_STRING(_))
        case xs                          => notImplemented[Id, EVALUATED]("toBase16String(bytes: ByteVector)", xs)
      }

    def toBase16String(checkLength: Boolean) =
      toBase16StringF("toBase16String", Map(V3 -> 10L, V9 -> 4L), TOBASE16, if (checkLength) Some(global.MaxBase16Bytes) else None)
    val toBase16String_1C = toBase16StringF("toBase16String_1C", Map(V9 -> 1L), TOBASE16_1C, Some(1024))

    def fromBase16StringF(name: String, complexities: Map[StdLibVersion, Long], id: Short, limit: Option[Int]): BaseFunction[NoContext] =
      NativeFunction(name, complexities, id, BYTESTR, ("str", STRING)) {
        case CONST_STRING(str: String) :: Nil => global.base16Decode(str, limit).leftMap(CommonError(_)).flatMap(x => CONST_BYTESTR(ByteStr(x)))
        case xs                               => notImplemented[Id, EVALUATED]("fromBase16String(str: String)", xs)
      }

    def fromBase16String(checkLength: Boolean) =
      fromBase16StringF("fromBase16String", Map(V3 -> 10L, V9 -> 4L), FROMBASE16, if (checkLength) Some(global.MaxBase16String) else None)
    val fromBase16String_1C = fromBase16StringF("fromBase16String_1C", Map(V9 -> 1L), FROMBASE16_1C, Some(global.MaxBase16String_1C))

    val v1Functions =
      Array(
        keccak256F,
        blake2b256F,
        sha256F,
        sigVerifyF(version),
        toBase58StringF,
        fromBase58StringF,
        toBase64String,
        fromBase64String
      )

    val v3Functions =
      Array(
        checkMerkleProofF,
        toBase16String(checkLength = false),
        fromBase16String(checkLength = false)
      )

    val fromV4Functions =
      Array(
        createMerkleRootF,
        toBase16String(checkLength = true),
        fromBase16String(checkLength = true) // from V3
      ) ++ sigVerifyL ++ keccak256F_lim ++ blake2b256F_lim ++ sha256F_lim

    val fromV9Functions = fromV4Functions ++ Array(
      fromBase64String_1C,
      fromBase16String_1C,
      toBase64String_1C,
      toBase16String_1C
    )

    val fromV1Ctx = CTX[NoContext](Seq(), Map(), v1Functions)
    val fromV3Ctx = fromV1Ctx |+| CTX[NoContext](Seq(), Map(), v3Functions)
    val fromV4Ctx = fromV1Ctx |+| CTX[NoContext](Seq(), Map(), fromV4Functions)
    val fromV6Ctx = fromV1Ctx |+| CTX[NoContext](Seq(), Map(), fromV4Functions)
    val fromV9Ctx = fromV1Ctx |+| CTX[NoContext](Seq(), Map(), fromV9Functions)

    version match {
      case V1 | V2      => fromV1Ctx
      case V3           => fromV3Ctx
      case V4 | V5      => fromV4Ctx
      case V6 | V7 | V8 => fromV6Ctx
      case V9           => fromV9Ctx
    }
  }

  def evalContext[F[_]: Monad](global: BaseGlobal, version: StdLibVersion, fixEcrecover: Boolean): EvaluationContext[NoContext, F] =
    build(global, version, fixEcrecover).evaluationContext[F]

  def compilerContext(global: BaseGlobal, version: StdLibVersion, fixEcrecover: Boolean): CompilerContext =
    build(global, version, fixEcrecover).compilerContext
}
