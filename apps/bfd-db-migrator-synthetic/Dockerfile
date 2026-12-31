FROM docker.io/flyway/flyway:13.14.0@sha256:28aa7627cfdef45afd8a49d69db01f119a70b88feed109bf0a43ce44f3cbb213

RUN apt-get update \
  && apt-get install -y --no-install-recommends --only-upgrade ca-certificates \
  && rm -rf /var/lib/apt/lists/*

COPY ./migrations /app/migrations

ENTRYPOINT [ \
  "flyway", \
  "-workingDirectory=/app", \
  "-locations=filesystem:migrations", \
  "-schemas=CMS_VDM_VIEW_MDCR_PRD,CMS_EDP_VIEW_CVM_PRAU_PRD" \
  ]
CMD ["migrate"]
