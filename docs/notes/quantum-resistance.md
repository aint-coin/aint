---
purpose: Implementation notes for quantum resistance (PQC port, what is swapped, what is dropped)
---

# Quantum resistance

Waves signatures and consensus rely on elliptic curves and RSA, all of which a large quantum computer breaks (Shor's algorithm): Curve25519 account signatures and VRF, BLS12-381 endorsements, secp256k1 Ethereum accounts, P-256 certificate checks, and RIDE `rsaVerify`. The hashes are already quantum-safe: SHA-256, Keccak-256 and BLAKE2b-256 are symmetric and only lose a sqrt factor to Grover, so 256-bit outputs keep 128-bit quantum security. Merkle proofs are hash-based and stay.

The port replaces the signature scheme with FIPS 204 ML-DSA (Dilithium) and drops the primitives that have no standardized post-quantum replacement. `MLDsa` in `lang/jvm/src/main/scala/com/aintcoin/crypto/MLDsa.scala` is the quantum-resistant primitive: a 32-byte seed expands deterministically into a key pair, and `sign`/`verify` keep the `Curve25519` shape. ML-DSA-87 (NIST security category 5, >= 256-bit quantum security) is the default; `ml_dsa_44`/`ml_dsa_65` trade smaller keys and signatures for category 2/3. Public keys are 2592 bytes and signatures 4627 bytes, so every place that serializes a key or proof must grow.

## Done

Account signatures are fully swapped from Curve25519 to ML-DSA. `crypto.sign`/`crypto.verify` (`node/.../crypto/package.scala`), `KeyPair`, `SeedKeyPair`, `PKKeyPair` and `PrivateKey` use `MLDsa`; `PrivateKey` is the 32-byte ML-DSA seed (`SeedLength`) and `PublicKey` is 2592 bytes (`KeyLength`). `Address.fromPublicKey` hashes whatever key bytes it gets, so addresses stay the same 26-byte base58 form, but every value changes because the key bytes changed. `Curve25519` in `lang/jvm` is now a thin delegate to `MLDsa` so existing import sites compile unchanged; `lang/.../Global.scala` `curve25519verify` (`sigVerify`) verifies with ML-DSA.

The VRF is reimplemented over ML-DSA instead of dropped. `crypto.signVRF` signs the hit source with ML-DSA and `crypto.verifyVRF` verifies that signature and returns `secureHash(signature)` as the 32-byte output, so `PoSSelector` sortition keeps its shape and the generation signature stays 32 bytes. `crypto.isWeakPublicKey` is always false (ML-DSA has no weak public keys), and the `checkWeakPk` parameters are kept as no-ops for call-site compatibility. `Block.GenerationVRFSignatureLength` now equals `SignatureLength` (the ML-DSA proof), and `PoSCalculator.generationSignature` hashes the full public key.

The RSA and ECDSA RIDE builtins are removed: `rsaVerify`, `ecrecover`, `p256Verify` and `validateCertificateChain` are gone from `BaseGlobal`, `CryptoContext`, both `Global` implementations and `FunctionIds`, and the `RSA.scala` and `P256Curve.scala` helpers are deleted. `sigVerify` stays and verifies with ML-DSA; `keccak256`, `blake2b256`, `sha256`, `checkMerkleProof` and `createMerkleRoot` stay.

Ethereum (secp256k1 ECDSA) is removed: `EthereumTransaction`, `EthRpcRoute`, `EthOrders`, `EthABIConverter`, `EthConverters`, `EthereumTransactionDiff`, `EthTxGenerator`, `EthHelpers` and the abi/eth test files are deleted, and `PublicKey.toAddress` no longer has an Ethereum branch. The protobuf `SignedTransaction.Transaction.EthereumTransaction` enum case and `EthereumTransactionMeta` remain in the database/protobuf layer for wire/history compatibility only: the enum case is rejected as "not supported" and is unreachable from new transactions.

BLS12-381 endorsements are replaced with ML-DSA. `BlsKeyPair`/`BlsPublicKey`/`BlsSignature` are aliases over ML-DSA (FIPS 204), and `BlsUtils` delegates to `MLDsa` sign/verify. ML-DSA has no aggregate signature, so `FinalizationVoting.aggregatedEndorsement` becomes a per-endorser `Seq[BlsSignature]` (`endorsements`), verified individually in `EndorsementStorage` and the appender; the protobuf finalization voting and `BlockSerializer` JSON carry the concatenated signatures. Sizes: public key 2592 B, signature 4627 B.

zk-SNARKs are removed: the `groth16Verify` and `bn256Groth16Verify` RIDE builtins and the `zwaves`/bn256 dependency are gone. `blst-java` and `curve25519-java` are removed from `Dependencies`, and the `curve25519-test` module is deleted; no `supranational`/`blst` classes remain in the jar.

## Size fallouts fixed

The key and signature growth broke several size limits and fixtures, all re-tuned:
- `BasicMessagesRepo.maxLength` = `DataTransaction.MaxBytes + Proofs.MaxProofs * crypto.SignatureLength + crypto.KeyLength + 1024`.
- `ContractLimits.MaxInvokeScriptSizeInBytes` = `5 * 1024 + 2592 + 4627`: `InvokeScriptTxValidator` measures the whole v1 invoke bytes, which carry the ML-DSA key and proof, so the Curve25519-era 5 KiB cap left no room for a signature and rejected every invoke transaction on the network. The 5 KiB payload budget stays; only the crypto overhead is added on top (for v2, which is measured on the protobuf invoke data alone, the same constant now allows that much more call data).
- `Proofs.MaxProofSize` = `crypto.SignatureLength` (was 64 — the "Too large proof" bug).
- `Block.GenerationVRFSignatureLength` = the ML-DSA signature length (was hardcoded 96, the old BLS sig size).
- `GenesisTransaction.generateSignature` returns the 32-byte `fastHash` (was `hash ++ hash`, a 64-byte fake that matched the old Ed25519 signature length but is rejected by the id matcher now that `SignatureLength` is 4627).

Stale test fixtures referencing the removed primitives were switched to `sigVerify`; `EcrecoverTest`, the `MicroBlockSpecification` Go-reference tests and the abi/eth test files are deleted. Main and test compile are green and the assembly builds.

## What stays

`Sha256`, `Blake2b256`, `Keccak256`, `fastHash`, `secureHash`, Merkle proofs, and all state, UTX and RocksDB layout except the serialized key and proof lengths.

## Remaining work

The PQC swap itself is complete: `version.sbt` is bumped to `1.0.1`, and the genesis was regenerated with `GenesisBlockGenerator` (now ML-DSA).

Changing the signature scheme is a hard fork: the chain id, address scheme and genesis change together, and old nodes cannot verify new blocks or vice versa. Addresses keep the 26-byte base58 form and still start with `3` (version byte 1); the second character is set by the chain id byte, so a `3A` prefix needs chain id `7` or `8`.
