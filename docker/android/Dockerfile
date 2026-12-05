# Container de desenvolvimento do Kasiel Messenger.
# Somente build — não embarca em produção.
#
# Uso:
#   docker compose -f docker/compose.yaml --profile build run --rm android
#   docker compose -f docker/compose.yaml --profile build run --rm android :app:testDebugUnitTest
#
# A primeira build baixa SDK e dependências (~1,5 GB). O cache do Gradle fica no volume
# nomeado "gradle-cache", então as builds seguintes são rápidas.

FROM eclipse-temurin:17-jdk-jammy

ARG ANDROID_API=37.1
ARG BUILD_TOOLS=37.0.0
ARG CMDLINE_TOOLS=11076708

ENV ANDROID_SDK_ROOT=/opt/android-sdk \
    ANDROID_HOME=/opt/android-sdk \
    GRADLE_USER_HOME=/root/.gradle \
    DEBIAN_FRONTEND=noninteractive

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates curl git unzip \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS}_latest.zip" -o /tmp/cmdline-tools.zip \
    && unzip -q /tmp/cmdline-tools.zip -d "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && mv "${ANDROID_SDK_ROOT}/cmdline-tools/cmdline-tools" "${ANDROID_SDK_ROOT}/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip

ENV PATH="${ANDROID_SDK_ROOT}/cmdline-tools/latest/bin:${ANDROID_SDK_ROOT}/platform-tools:${PATH}"

RUN yes | sdkmanager --licenses > /dev/null \
    && sdkmanager --install \
        "platform-tools" \
        "platforms;android-${ANDROID_API}" \
        "build-tools;${BUILD_TOOLS}" > /dev/null

WORKDIR /workspace

# O wrapper do projeto é montado em runtime; sem projeto, apenas abre o shell.
CMD ["bash"]
