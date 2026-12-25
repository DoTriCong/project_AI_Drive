# Wayly: một dịch vụ duy nhất gồm giao diện (Vite) + API (Spring Boot).
# Build ở thư mục gốc của repo:  docker build -t wayly .

# ---- Bước 1: build giao diện ----
FROM node:20-alpine AS web
WORKDIR /web
COPY wayly/wayly-frontend/package.json wayly/wayly-frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY wayly/wayly-frontend/ ./
RUN npm run build

# ---- Bước 2: build API, nhúng giao diện vào thư mục static ----
FROM eclipse-temurin:17-jdk AS api
WORKDIR /app
COPY wayly/wayly-backend/gradlew wayly/wayly-backend/settings.gradle wayly/wayly-backend/build.gradle ./
COPY wayly/wayly-backend/gradle gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
 && ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true
COPY wayly/wayly-backend/src src
COPY --from=web /web/dist/ src/main/resources/static/
RUN ./gradlew --no-daemon bootJar -x test \
 && cp "$(ls build/libs/*.jar | grep -v plain | head -n 1)" app.jar

# ---- Bước 3: ảnh chạy thật, nhẹ, không chạy bằng root ----
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home wayly
COPY --from=api /app/app.jar app.jar
USER wayly
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
