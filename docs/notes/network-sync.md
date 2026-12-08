---
purpose: Implementation notes for block id lists on the wire and for diagnosing a stalled node-to-node sync
---

# One message per block id shape

A block id is a block signature up to `Block.ProtoBlockVersion` and a header hash after it (`Block.idFromHeader`), so on this chain the genesis id is `crypto.SignatureLength` bytes (4627, ML-DSA) and every other id is `DigestLength` (32). Neither signature message can carry both shapes: `GetSignatures` (20) and `Signatures` (21) store ids with no length prefix, so every id must be exactly `SignatureLength` bytes, and `GetBlockIdsSpec` (32) and `BlockIdsSpec` (33) store each length in one signed byte, so an id must fit in a byte. `MessageCodec` picks the message by the list: fixed-width when every id is a block signature, length-prefixed otherwise, dropping the signature-shaped ids, which are pre-proto anchors the receiver already has (it requests the ids it does not know).

The choice used to be made by the *remote's* handshake version (`>= 1.2.0`, upstream's release numbering, while this fork announces 1.0.1), so every `Signatures` reply went out fixed-width and was truncated at the first proto id: a node at genesis got just its genesis id back, concluded "sync with node complete" and stayed at height 1 forever, while each peer block was dropped at DEBUG with `Block is not a child of the last block or its parent`. A node above height 1, whose anchors are all proto ids, matched neither branch and threw `Can't send message ...`. Routing a list that contains a 4627-byte id through the length-prefixed message throws in `BlockIdSeqSpec.serializeData` (`isValidByte`), so an anchor of that shape can only ever travel fixed-width. `MessageCodecSpec` pins all of it.

Both ends must run a build with this fix. An older peer truncates the reply with its own encoder, so neither a version announcement nor decoder tolerance gets an extension out of it, and announcing 1.2.0 to it only turns the truncation into that `isValidByte` assertion.

The one thing the pruning cannot express is a fork whose only common block is the genesis, asked from a node above height 1: its anchors are proto ids, the genesis anchor is dropped, and a peer that shares none of them answers with an empty list, which `RxExtensionLoader` reads as "peer is likely on a fork" and answers with a blacklist. Such a node has to be rolled back or resynced instead. Lifting that would mean a length prefix wider than a byte in `BlockIdSeqSpec`, i.e. a message format that older builds cannot parse at all.

# Diagnosing a stalled sync

`Peer score <n> has no new block ids after <id>, treating sync with it as complete` at DEBUG (it was TRACE) means the peer answered with nothing above the anchors we sent. Between current builds that is a genuine "up to date"; while the local node sits at genesis and the peer's score is higher, the peer truncated the list and runs an older build. A stalled node logs one `Requesting signatures, last N are [...]` per new peer score, then that line, and nothing else; `Could not append Block(...): BlockAppendError(Block is not a child of the last block or its parent, ...)` for each peer block in between is expected and is not the failure. A healthy sync logs `Requesting signatures` once, then `Requesting <n> blocks` at TRACE, applies the extension, and `/blocks/height` climbs.
