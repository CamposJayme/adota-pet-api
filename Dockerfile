# Etapa 1: compila o projeto (JDK)
FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace

# Dependências primeiro: só baixa de novo se o pom.xml ou o wrapper mudar
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw --batch-mode dependency:go-offline

# Os testes rodam no CI: o Testcontainers precisa de um Docker, que não existe aqui
COPY src/ src/
RUN ./mvnw --batch-mode package -DskipTests

# Separa o jar em camadas
RUN cp target/*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Etapa 2: roda a aplicação (JRE)
FROM eclipse-temurin:25-jre-noble
WORKDIR /application

RUN groupadd --gid 10001 app \
    && useradd --uid 10001 --gid app --no-log-init --no-create-home --shell /usr/sbin/nologin app

# Da camada que menos muda para a que mais muda
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "application.jar"]