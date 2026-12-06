# Imagem da API para hospedar fora desta máquina (hoje, no Render). Veja "Hospedagem" no README.
# Primeira etapa: compila com o Maven e o JDK 21. Os testes rodam antes do push, com ./mvnw test.
FROM maven:3-eclipse-temurin-21 AS compilacao
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

# Segunda etapa: só o Java para rodar (sem Maven nem código-fonte), o que deixa a imagem menor.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=compilacao /app/target/*.jar api.jar
# A porta vem da variável PORT, que o Render define (server.port no application.properties).
EXPOSE 8080
# O plano gratuito do Render tem 512 MB de memória: a JVM usa no máximo 75% disso.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "api.jar"]
