# 8. feladat (bonusz): ket lepeses (multi-stage) build

# 1. lepes: forditas egy Mavenes image-ben, ebbol jon letre a jar
FROM maven:3-eclipse-temurin-21 AS builder
WORKDIR /build
# Elobb csak a pom: igy a fuggosegek letoltese kulon reteg, es kodvaltozaskor nem kell ujra letolteni
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# A tesztek adatbazist igenyelnenek, az image epitesekor kihagyjuk oket
RUN mvn -B -q package -DskipTests

# 2. lepes: csak a futtatashoz szukseges JRE es a kesz jar kerul a vegso image-be
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
