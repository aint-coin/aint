package com.aintcoin.features.api

import com.aintcoin.state.Height

case class ActivationStatus(height: Height, votingInterval: Int, votingThreshold: Int, nextCheck: Height, features: Seq[FeatureActivationStatus])
