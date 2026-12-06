FROM gradle:9.4-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/build/install/kasiel-backend/ ./
ENV STORAGE_MODE=local \
    STORAGE_DIR=/app/data/uploads \
    STATE_FILE=/app/data/state.json
VOLUME ["/app/data"]
EXPOSE 8085
ENTRYPOINT ["bin/kasiel-backend"]
