FROM public.ecr.aws/amazonlinux/amazonlinux:2023.12.20261211.0-minimal@sha256:61651abb4788ccd16a5b9425e6f0827798b9750ec9d038b2e8c23181972edcfa AS base

# shadow-utils provides groupadd and useradd.
RUN dnf -y upgrade && \
    dnf -y install java-25-amazon-corretto-headless shadow-utils && \
    dnf -y clean all && \
    rm -rf /var/cache

FROM base AS java

ARG javaagent_dir=/opt/jmx_exporter
ARG javaagent_version=1.7.0
ARG javaagent_checksum=0ad843261c567d1924a017d542e14c40f2afff523d940c25ee000742fde4b3a9

RUN mkdir -p ${javaagent_dir} \
    && curl -fsSL -o ${javaagent_dir}/jmx_prometheus_javaagent.jar "https://github.com/prometheus/jmx_exporter/releases/download/${javaagent_version}/jmx_prometheus_javaagent-${javaagent_version}.jar" \
    && echo "${javaagent_checksum} ${javaagent_dir}/jmx_prometheus_javaagent.jar" | sha256sum --check --status

ADD opt/jmx_exporter/config.yaml ${javaagent_dir}/config.yaml

ARG datadogagent_dir=/opt/datadog
ARG datadogagent_version=1.69.1
ARG datadogagent_checksum=07416b4005ce560893561b6a03d97f0674a8c7e721ecb517e2baeae60e85f673

RUN mkdir -p ${datadogagent_dir} \
    && curl -fsSL -o ${datadogagent_dir}/dd-java-agent.jar "https://github.com/DataDog/dd-trace-java/releases/download/v${datadogagent_version}/dd-java-agent-${datadogagent_version}.jar" \
    && echo "${datadogagent_checksum} ${datadogagent_dir}/dd-java-agent.jar" | sha256sum --check --status

ENV USER=nonroot
ENV UID=1001
ENV GID=1001
# Java task definitions use a read-only root filesystem and mount a writable task
# volume at `/tmp`. ECS has no ownership setting for this task-scoped volume.
# Without `VOLUME ["/tmp"]`, root owns the task volume and `nonroot` cannot write
# to `/tmp`. A tmpfs is not suitable for every task because some tasks (for
# example, `ccw-pipeline`) download multi-GiB files to `/tmp`. Mode `1777` is the
# usual mode for `/tmp`.
RUN groupadd --system --gid ${GID} ${USER} \
  && useradd --system --gid ${GID} --uid ${UID} --create-home ${USER} \
  && mkdir -p /app \
  && chown -R ${USER}:${USER} /app \
  && chown ${USER}:${USER} /tmp \
  && chmod 1777 /tmp

USER nonroot
VOLUME ["/tmp"]
