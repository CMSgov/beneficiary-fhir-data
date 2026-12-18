FROM ghcr.io/astral-sh/uv:0.13.6-python3.14-alpine@sha256:a069b57ec30ef94da43700a7332b162a13adb0b8a1cfba4e0b62c1a9727153c4

# Install the project's dependencies using the lockfile and settings
COPY pyproject.toml uv.lock .python-version /
COPY apps/bfd-model-idr /apps/bfd-model-idr
COPY apps/utils/model-common /apps/utils/model-common
RUN apk update && apk add build-base compiler-rt clang
# building snowpark with gcc produces "error: unrecognized command-line option '--rtlib=compiler-rt'"
# so we have to force usage of clang here
ENV CC=clang
ENV CXX=clang++

RUN uv sync --no-install-project --project /apps/bfd-model-idr
