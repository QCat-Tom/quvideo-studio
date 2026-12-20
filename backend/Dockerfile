# 构建阶段：Maven + JDK 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY backend/pom.xml ./pom.xml
RUN mvn -B -q dependency:go-offline

COPY backend/src ./src
# 模板封面与演示素材由后端以 /demo/** 静态映射，必须一起进镜像
COPY assets ./assets

RUN mvn -B -DskipTests package

# 运行阶段：仅 JRE，非 root 用户
FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app

RUN groupadd --system studio \
    && useradd --system --gid studio --home-dir /app studio \
    && mkdir -p /data/storage \
    && chown -R studio:studio /app /data/storage

COPY --from=build /build/target/studio-backend-0.1.0-SNAPSHOT.jar /app/app.jar
COPY --from=build /build/assets /app/assets

ENV SERVER_PORT=8080 \
    STORAGE_ROOT=/data/storage \
    STUDIO_ASSETS_ROOT=/app/assets \
    JAVA_OPTS=""

EXPOSE 8080
USER studio

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
