# Ferryman build sandbox: Eclipse Temurin 21 JDK + Maven 3.9, running as a non-root user.
# Every build of a target project runs in a container from this image, never on the host.
#
# The official Maven image is Eclipse Temurin 21 JDK with Maven installed and checksum-verified.
FROM maven:3.9.12-eclipse-temurin-21

# Shared Maven cache. Ferryman mounts a named volume here; on first use Docker copies
# this folder (and its ownership) into the empty volume, so the non-root user can write to it.
# Maven itself (and in-process plugins like OpenRewrite) may use 60% of the container's memory; the JVM default of 25%
# runs out on large projects (hawkbit's recipe: "Java heap space" at about 1 GB of a 4 GB container). The rest is left
# for Surefire's forked test JVMs.
ENV MAVEN_OPTS="-XX:MaxRAMPercentage=60.0"
# Forked javac (the fix loop builds with -Dmaven.compiler.fork=true) reports every error, not just the first 100.
ENV JDK_JAVAC_OPTIONS="-Xmaxerrs 10000"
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
