# Собираем приложение на Java 21 вместе с тестами и проверкой форматирования.
FROM eclipse-temurin:21-jdk-noble@sha256:a09e64f4976df9c4f2029c6abe64fc26f069a342ec9a7f147dce7b1933ebda16 AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
COPY docker/Healthcheck.java docker/Healthcheck.java
# Собираем приложение, healthcheck и заранее достаем библиотеку libjansi.so из jar-архива Maven.
# Без этого при запуске тестов Maven попытается распаковать её в /tmp, что вызовет ошибку.
RUN --mount=type=cache,target=/root/.m2 \
    sh ./mvnw -B -ntp verify \
    && mkdir -p /health \
    && javac --release 21 -d /health docker/Healthcheck.java \
    && maven_home="$(sh ./mvnw -B -ntp --version | sed -n 's/^Maven home: //p')" \
    && test -x "$maven_home/bin/mvn" \
    && cp -a "$maven_home" /opt/maven \
    && cp -a /root/.m2/repository /opt/m2 \
    && mkdir -p /opt/jansi \
    && (cd /opt/jansi && jar xf /opt/maven/lib/jansi-2.4.2.jar) \
    && jansi_os="$(java -cp /opt/maven/lib/jansi-2.4.2.jar org.fusesource.jansi.internal.OSInfo)" \
    && cp "/opt/jansi/org/fusesource/jansi/internal/native/$jansi_os/libjansi.so" /opt/libjansi.so
# Для проверки PostgreSQL сохраняем Maven и зависимости, чтобы тесты могли запускаться без скачивания.
FROM eclipse-temurin:21-jdk-noble@sha256:a09e64f4976df9c4f2029c6abe64fc26f069a342ec9a7f147dce7b1933ebda16 AS integration-tests
WORKDIR /workspace
COPY --from=build /opt /opt
COPY --from=build /opt/libjansi.so /opt/maven/lib/jansi-native/libjansi.so
COPY --from=build /workspace/pom.xml ./
COPY --from=build /workspace/src ./src
COPY --from=build /workspace/docker ./docker
USER 10001:10001
ENV HOME=/tmp
# Библиотека для консоли уже находится в образе, поэтому Maven не пытается исполнять её из временной папки.
ENV MAVEN_OPTS="-Xmx384m -Duser.home=/tmp -Dfile.encoding=UTF-8"
ENTRYPOINT ["/opt/maven/bin/mvn", "-B", "-ntp", "-o", "-Dmaven.repo.local=/opt/m2", "verify"]
# В рабочий контейнер переносим только готовое приложение и проверку готовности.
FROM eclipse-temurin:21-jre-noble@sha256:ac595159aa2209f07a2331efa8a8ce4278b77a7b76a9365a0f173786d5067a9e AS application
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/learningplatformapp-1.0.0.jar /app/application.jar
COPY --from=build /health/Healthcheck.class /health/Healthcheck.class
USER 10001:10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -Dfile.encoding=UTF-8 -Duser.timezone=UTC"
HEALTHCHECK --interval=5s --timeout=5s --start-period=60s --retries=15 CMD ["java", "-cp", "/health", "Healthcheck", "http://localhost:8080/actuator/health/readiness"]
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
