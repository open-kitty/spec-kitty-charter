# The charter service's container image (ADR-0103, #234): the released jar, unchanged, on a Temurin 25 runtime.
# scripts/release/build-image.sh builds it, for linux/amd64 and linux/arm64; its context holds the jar as service.jar,
# an empty config-root/, LICENSE and NOTICE. Nothing is run while building, so either platform builds on the other without emulation.
#
# The image holds no secret and no pack. It sets no profile: activate the container profile yourself
# (SPRING_PROFILES_ACTIVE=container, ADR-0041 decision 1), and mount the secrets on /run/secrets.
# The base is 25-jre-noble; take a newer digest to pick up a Java or operating system fix.
FROM eclipse-temurin:25-jre-noble@sha256:e1f573688f5faf6da5726c0edc3a52bfd8b160f512532ba3aa5a37a79d5c9ffb

ARG VERSION
ARG REVISION
LABEL org.opencontainers.image.source="https://github.com/open-kitty/spec-kitty-charter" \
      org.opencontainers.image.url="https://github.com/open-kitty/spec-kitty-charter/releases/tag/v${VERSION}" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.revision="${REVISION}" \
      org.opencontainers.image.licenses="EUPL-1.2+" \
      org.opencontainers.image.title="Charter charter-service" \
      org.opencontainers.image.description="The Charter service, the jar of release v${VERSION} on Java 25."

COPY LICENSE LICENSE-MIT NOTICE /usr/share/doc/charter/
# The conventional unprivileged id, as the Events images have. A mounted secret file must be readable by it.
USER 65532:65532
COPY --chown=65532:65532 config-root/ /var/lib/spec-kitty/charter/
COPY service.jar /opt/charter/charter-service.jar

# The configuration root under the container profile (ADR-0041 decision 5): a volume, so packs and activations are never
# written into the container's own layer.
ENV CHARTER_CONFIGROOT=/var/lib/spec-kitty/charter
VOLUME /var/lib/spec-kitty/charter
# The container profile's port (application-container.yaml).
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/opt/charter/charter-service.jar"]
