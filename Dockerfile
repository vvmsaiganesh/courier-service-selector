# Build stage: compile the Java sources with the JDK.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY src ./src
RUN mkdir -p out && javac -d out $(find src -name "*.java")

# Runtime stage: only the JRE plus compiled classes and static web assets.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY web ./web
ENV PORT=8080
EXPOSE 8080
CMD ["sh", "-c", "java -cp out courier.web.WebServer ${PORT:-8080}"]
