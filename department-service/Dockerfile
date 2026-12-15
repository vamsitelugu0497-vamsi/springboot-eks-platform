FROM eclipse-temurin:21-jre

WORKDIR /opt/app

COPY target/*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java","-jar","app.jar"]
