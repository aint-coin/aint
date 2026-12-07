package com.aintcoin.ride.runner.db

trait RideDb extends AutoCloseable {
  def access: RideDbAccess
}
