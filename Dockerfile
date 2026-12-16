FROM alpine:3.23 AS java-runtime
RUN apk add --no-cache openjdk17-jre-headless

FROM java-runtime AS build
RUN apk add --no-cache openjdk17-jdk maven
WORKDIR /build
COPY pom.xml ./
COPY src ./src
RUN --mount=type=cache,target=/root/.m2/repository mvn --batch-mode --no-transfer-progress package

FROM java-runtime AS app
WORKDIR /app
COPY --from=build /build/target/hosting-provider-*.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
