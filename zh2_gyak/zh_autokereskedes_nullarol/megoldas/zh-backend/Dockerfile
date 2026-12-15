# Bonusz: ket lepeses (multi-stage) build. A Java verzio egyezzen a pom.xml-lel (25)!

# 1. lepes: forditas egy Mavenes image-ben, ebbol jon letre a jar
FROM maven:3-eclipse-temurin-25 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# 2. lepes: csak a futtatashoz szukseges JRE + a kesz jar
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
