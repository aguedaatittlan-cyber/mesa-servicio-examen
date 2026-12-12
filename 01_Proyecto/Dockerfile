FROM maven:3.9.11-eclipse-temurin-17 AS compilacion
WORKDIR /proyecto
COPY pom.xml .
COPY src/main src/main
RUN mvn --batch-mode --no-transfer-progress -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=compilacion /proyecto/target/mesa-servicio-1.0.0.jar /app/mesa-servicio.jar
ENV SERVER_ADDRESS=0.0.0.0
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/mesa-servicio.jar"]