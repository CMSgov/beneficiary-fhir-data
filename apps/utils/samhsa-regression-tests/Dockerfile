FROM ghcr.io/astral-sh/uv:0.14.0@sha256:63f073253f2826c7776cfd6072c08003422c4ada0ed87c7edc734ad2358f2c7f AS uv

FROM public.ecr.aws/lambda/python:3.15.2026.12.18.06-arm64@sha256:9e933b6b4b1fe4bda3e5433a81a4402766c3b3b608fe95fe7a8167fd7363b351 AS lambda

# First, bundle the dependencies into the task root.
FROM lambda AS builder
# Enable bytecode compilation, to improve cold-start performance.
ENV UV_COMPILE_BYTECODE=1
# Disable installer metadata, to create a deterministic layer.
ENV UV_NO_INSTALLER_METADATA=1
# Enable copy mode to support bind mount caching.
ENV UV_LINK_MODE=copy
# Bundle the dependencies into the Lambda task root via `uv pip install --target`.
#
# Scope the export to this workspace member with --project. Skip development dependencies
# with --no-dev. This layer changes only when the workspace `uv.lock` or this member's
# `pyproject.toml` changes.
COPY pyproject.toml uv.lock .python-version ./
COPY apps/utils/samhsa-regression-tests/pyproject.toml apps/utils/samhsa-regression-tests/pyproject.toml
RUN --mount=from=uv,source=/uv,target=/bin/uv \
  --mount=type=cache,target=/root/.cache/uv \
  uv export --frozen --no-dev --no-editable \
    --project apps/utils/samhsa-regression-tests -o requirements.txt && \
  uv pip install -r requirements.txt --target "${LAMBDA_TASK_ROOT}"

FROM lambda
# Copy the runtime dependencies from the builder stage.
COPY --from=builder ${LAMBDA_TASK_ROOT} ${LAMBDA_TASK_ROOT}
# Copy the application code.
COPY apps/utils/samhsa-regression-tests/app ${LAMBDA_TASK_ROOT}/app
# Bundle the security labels used by the server-ng SAMHSA filter alongside the application code.
COPY apps/bfd-server-ng/src/main/resources/security_labels.yml ${LAMBDA_TASK_ROOT}/app/security_labels.yml
CMD [ "app.handler.handler" ]
