FROM mcr.microsoft.com/devcontainers/base:ubuntu

ARG DEBIAN_FRONTEND=noninteractive

RUN apt-get update && \
    apt-get install -y curl gnupg ca-certificates && \
    mkdir -p /usr/share/man/man1 && \
    echo "deb https://repo.scala-sbt.org/scalasbt/debian all main" \
      | tee /etc/apt/sources.list.d/sbt.list && \
    curl -sL https://keyserver.ubuntu.com/pks/lookup?op=get\&search=\
0x2EE0EA64E40A89B84B2DF73499E82A75642AC823 \
      | gpg --dearmor \
      | tee /usr/share/keyrings/sbt.gpg > /dev/null && \
    echo "deb [signed-by=/usr/share/keyrings/sbt.gpg] \
https://repo.scala-sbt.org/scalasbt/debian all main" \
      | tee /etc/apt/sources.list.d/sbt.list && \
    apt-get update && \
    apt-get install -y openjdk-21-jdk sbt && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

USER vscode
WORKDIR /workspaces/event-pipeline
