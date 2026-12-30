FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/code212-projets-1.0.0.jar /app/app.jar
EXPOSE 8080
CMD ["java", "-cp", "/app/app.jar", "ma.uca.code212.projets.ServeurCode212"]
