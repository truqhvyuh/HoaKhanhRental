# HoaKhanhRental cloud image: React static files are served by Spring Boot,
# so the public deployment needs only one web service and one PostgreSQL.

FROM node:22-alpine AS frontend-build
WORKDIR /build/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /build
COPY backend/backend/pom.xml backend/backend/pom.xml
COPY backend/backend/src backend/backend/src
COPY --from=frontend-build /build/frontend/dist/ backend/backend/src/main/resources/static/
RUN mvn -f backend/backend/pom.xml -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app \
    && mkdir -p /app/uploads/rooms \
    && chown -R app:app /app
COPY --from=backend-build /build/backend/backend/target/backend-0.0.1-SNAPSHOT.jar /app/app.jar
COPY --chown=app:app backend/backend/uploads/rooms/ /app/uploads/rooms/
USER app
ENV APP_UPLOAD_DIR=/app/uploads/rooms \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
