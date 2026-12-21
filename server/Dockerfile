FROM node:22-slim

RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates adb && \
    ARCH=$(dpkg --print-architecture) && \
    case "$ARCH" in amd64) DOCKER_ARCH=x86_64 ;; arm64) DOCKER_ARCH=aarch64 ;; *) DOCKER_ARCH="$ARCH" ;; esac && \
    curl -fsSL "https://download.docker.com/linux/static/stable/${DOCKER_ARCH}/docker-28.5.2.tgz" -o /tmp/docker.tgz && \
    tar -xzf /tmp/docker.tgz -C /tmp && \
    mv /tmp/docker/docker /usr/local/bin/docker && \
    rm -rf /tmp/docker /tmp/docker.tgz /var/lib/apt/lists/*

WORKDIR /app
COPY package.json ./
COPY server.js ./
RUN npm install --omit=dev

EXPOSE 8080
CMD ["node", "server.js"]
