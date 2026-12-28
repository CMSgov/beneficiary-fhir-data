FROM docker.io/flyway/flyway:13.15.0@sha256:9066bae496d1a249a5e70d181e6cf9e0cf3541f7aa9c910c9be28c80cae2e824

RUN apt-get update \
  && apt-get install -y --no-install-recommends --only-upgrade ca-certificates \
  && rm -rf /var/lib/apt/lists/*

COPY ./migrations /app/migrations
COPY ./callbacks /app/callbacks

ENTRYPOINT [ \
  "flyway", \
  "-workingDirectory=/app", \
  "-locations=filesystem:migrations", \
  "-callbackLocations=filesystem:callbacks", \
  "-schemas=idr" \
  ]
CMD ["migrate"]
