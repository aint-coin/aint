package com.aintcoin.features.api

import com.aintcoin.features.BlockchainFeatureStatus
import com.aintcoin.state.Height

case class FeatureActivationStatus(
    id: Short,
    description: String,
    blockchainStatus: BlockchainFeatureStatus,
    nodeStatus: NodeFeatureStatus,
    activationHeight: Option[Height],
    supportingBlocks: Option[Int]
)
