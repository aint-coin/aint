package com.aintcoin.ride.runner.caches.disk

import com.aintcoin.ride.runner.db.HasTestDb
import com.aintcoin.{BaseTestSuite, HasTestAccounts}

trait DiskTestSuite extends BaseTestSuite with HasTestDb with HasTestAccounts
