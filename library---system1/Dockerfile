FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY backend/src ./backend/src
RUN mkdir -p backend/out && javac -d backend/out $(find backend/src -name "*.java")

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/backend/out ./backend/out
COPY fronted ./fronted
ENV PORT=8080
ENV LIBRARY_DATA_DIR=/app/backend/data
EXPOSE 8080
CMD ["java", "-cp", "backend/out", "Main"]
