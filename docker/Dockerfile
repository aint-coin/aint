ARG baseImage=eclipse-temurin:21-jre-noble
FROM $baseImage

ARG TARGETARCH

ENV AINT_LOG_LEVEL=INFO
ENV AINT_LOG_JAVA_OPTS=true

ENV AINT_HEAP_SIZE=2g
ENV AINT_NETWORK=mainnet

SHELL ["/bin/bash", "-c"]

# Node files
ENV WVDATA=/var/lib/aint
ENV WVLOG=/var/log/aint
ENV AINT_INSTALL_PATH=/usr/share/aint
ENV AINT_CONFIG=/etc/aint/aint.conf

# Setup node. No USER instruction: entrypoint.sh takes ownership of bind-mounted data and log directories as root, then
# drops to aint (uid 999). Only those two directories are writable by aint; code stays root-owned, so a compromised
# node cannot rewrite what root runs on the next start.
RUN groupadd -r aint --gid=999; \
    useradd -r -g aint --uid=999 --home-dir=$WVDATA --shell=/bin/bash aint; \
    install -d -o aint -g aint -m 755 $WVDATA $WVLOG; \
    install -d -m 755 $AINT_INSTALL_PATH


# Ahead of the COPYs below: it is the only instruction left that touches the filesystem, and running it after them
# would force BuildKit to materialize the merged --link layers instead of ending the build with them.
WORKDIR $WVDATA

# `sbt stageForDocker` lays the node and grpc-server files out under target/: third-party jars in lib/, the ones that
# exist per platform in native/<arch>/, Aint's own jars and scripts in app/. Copying them as separate layers keeps the
# big one cached across builds that only changed Aint code, and copying (rather than unpacking a tarball in a RUN)
# needs no emulation on a cross-platform build. Nothing is downloaded at build time.
# --chmod: the node runs as aint, and stageForDocker never refreshes the mode of a staged file it considers unchanged,
# so a stale 0600 jar in docker/target would otherwise reach the image unreadable. X keeps directories and scripts executable.
COPY --link --chmod=u=rwX,go=rX target/lib $AINT_INSTALL_PATH/lib
COPY --link --chmod=u=rwX,go=rX target/native/$TARGETARCH $AINT_INSTALL_PATH/lib
COPY --link --chmod=u=rwX,go=rX target/app $AINT_INSTALL_PATH
COPY --link --chmod=755 entrypoint.sh $AINT_INSTALL_PATH/bin/entrypoint.sh


EXPOSE 1337 7331 6863 6862 6870
VOLUME $WVDATA
VOLUME $WVLOG
VOLUME $AINT_INSTALL_PATH/lib/plugins

HEALTHCHECK CMD curl -f http://localhost:1337/node/status || exit 1

STOPSIGNAL SIGINT
ENTRYPOINT ["/usr/share/aint/bin/entrypoint.sh"]
