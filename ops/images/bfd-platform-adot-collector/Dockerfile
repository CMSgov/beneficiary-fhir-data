# Prepare a /tmp directory. COPY --from does not preserve the directory's
# ownership or mode from the source stage, so set them explicitly with
# --chown and --chmod. The upstream image's user (aoc, UID 4317) must be able
# to write to the tmp volume mounted by the task definition.
FROM public.ecr.aws/amazonlinux/amazonlinux:2023.12.20261102.0-minimal@sha256:d4495d25da60ef3f2d44bc7f6a2dd2ec1646c14414e0dfaaa44dc3ff653e1c2b AS tmp
RUN mkdir -p /tmp

FROM public.ecr.aws/aws-observability/aws-otel-collector:v0.47.0@sha256:40a7eb9bfa58871d5d6dbdfcb146bc9d7eb4f149b42bd653809cd5b980af0cc4
COPY --from=tmp --chown=4317:4317 --chmod=1777 /tmp /tmp
VOLUME ["/tmp"]
