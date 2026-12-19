
FROM eclipse-temurin:17-jdk AS build

WORKDIR /app

COPY src/StudyPlanner.java src/StudyPlanner.java

RUN mkdir -p out && \
    javac --add-modules jdk.httpserver -d out src/StudyPlanner.java

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/out ./out
COPY src/web ./src/web

EXPOSE 10000

CMD ["java", "--add-modules", "jdk.httpserver", "-cp", "out", "StudyPlanner"]
