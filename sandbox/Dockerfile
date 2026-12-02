# Ferryman build sandbox: Eclipse Temurin 21 JDK + Maven 3.9, running as a non-root user.
# Every build of a target project runs in a container from this image, never on the host.
#
# The official Maven image is Eclipse Temurin 21 JDK with Maven installed and checksum-verified.
FROM maven:3.9.12-eclipse-temurin-21

# Shared Maven cache. Ferryman mounts a named volume here; on first use Docker copies
# this folder (and its ownership) into the empty volume, so the non-root user can write to it.
# File locks let parallel builds (ferryman bench --parallel) share the cache without corrupting it.
ENV MAVEN_ARGS="-Dmaven.repo.local=/m2/repository -Daether.syncContext.named.factory=file-lock -Daether.syncContext.named.nameMapper=file-gav"

RUN useradd --create-home --shell /bin/bash ferryman \
    && mkdir -p /m2/repository /work \
    && chown -R ferryman:ferryman /m2 /work

# The base image's entrypoint copies settings into /root/.m2, which a non-root user cannot use.
ENTRYPOINT []

USER ferryman
WORKDIR /work

CMD ["mvn", "--version"]
