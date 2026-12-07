#!/bin/bash

AINT_VERSION=$(cut -d\" -f2 ../version.sbt)

docker build \
  --build-arg SBT_VERSION=$(cut -d= -f2 ../project/build.properties) \
  --build-arg AINT_VERSION=$AINT_VERSION \
  --pull \
  -t wavesplatform/node-sbt-builder:$AINT_VERSION \
  - < node-sbt-builder.Dockerfile
