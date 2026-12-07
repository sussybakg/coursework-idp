FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml                  pom.xml
COPY protocol/pom.xml         protocol/pom.xml
COPY backend/pom.xml          backend/pom.xml

COPY client/pom.xml           client/pom.xml

COPY protocol/src             protocol/src
COPY backend/src              backend/src

RUN --mount=type=cache,id=idp-maven-repository,target=/root/.m2/repository,sharing=locked \
    mvn -B -pl backend -am package dependency:copy-dependencies \
        -DoutputDirectory=target/lib -DincludeScope=runtime \
        -DskipTests -Dcheckstyle.skip -Dpmd.skip \
        -Dspotless.check.skip=true -Djacoco.skip=true

FROM eclipse-temurin:17-jre

RUN apt-get update \
 && apt-get install -y --no-install-recommends libgomp1 libstdc++6 \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /build/backend/target/backend-1.0-SNAPSHOT.jar  app.jar
COPY --from=build /build/backend/target/lib                       lib
COPY backend/ocr_models                                          backend/ocr_models

ENV SERVER_PORT=6666 \
    STORAGE_DIR=/data/uploads \
    REPORTS_DIR=/data/reports \
    LOG_DIR=/data/logs

VOLUME /data
EXPOSE 6666

ENTRYPOINT ["java", "-cp", "app.jar:lib/*", "org.coursework.app.App"]
