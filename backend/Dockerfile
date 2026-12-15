# ---- 빌드 ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
# 의존성 먼저 받아서 캐시 (소스만 바뀌면 이 단계는 다시 안 함)
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon -q > /dev/null
COPY src src
# 테스트는 로컬 PostgreSQL 이 필요해서 이미지 빌드에서는 건너뜀 (로컬에서 ./gradlew test)
RUN ./gradlew bootJar -x test --no-daemon -q && cp build/libs/*-SNAPSHOT.jar app.jar

# ---- 실행 ----
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 app
COPY --from=build /app/app.jar app.jar
USER app

# Render 무료(512MB) 에 맞춘 JVM 설정
# - 힙은 컨테이너 메모리의 60%, 나머지는 메타스페이스·스레드 스택 등
# - SerialGC: 메모리를 가장 적게 쓰는 GC (CPU 1개 미만인 무료 인스턴스에 적합)
# - TieredStopAtLevel=1: 최적화를 덜 하는 대신 시작이 빠름 (잠들었다 깨어날 때 유리)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:MaxMetaspaceSize=128m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
