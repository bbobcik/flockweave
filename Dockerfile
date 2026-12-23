FROM eclipse-temurin:25-jre
ARG VERSION=1.0.0
ARG REVISION=local
LABEL org.opencontainers.image.title="Flockweave" \
      org.opencontainers.image.source="https://github.com/bbobcik/flockweave" \
      org.opencontainers.image.licenses="MPL-2.0" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.revision="${REVISION}"

RUN mkdir -p /var/lib/flockweave && chown 1000:1000 /var/lib/flockweave
COPY LICENSE /opt/flockweave/LICENSE
COPY backend/build/libs/backend-${VERSION}.jar /opt/flockweave/flockweave.jar
WORKDIR /var/lib/flockweave
USER 1000:1000
ENV SERVER_ADDRESS=0.0.0.0 FLOCKWEAVE_BOOTSTRAP_GENERATE=true
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=3 \
    CMD ["bash", "-ec", "exec 3<>/dev/tcp/127.0.0.1/8080; printf 'GET / HTTP/1.0\\r\\nHost: localhost\\r\\n\\r\\n' >&3; read -r proto status rest <&3; test \"$status\" = 200"]
ENTRYPOINT ["java", "-Dflockweave.backups=/backups", "-jar", "/opt/flockweave/flockweave.jar"]
