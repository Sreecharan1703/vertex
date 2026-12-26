package com.vertex.vertex.factory;

import java.util.Locale;

public final class DockerfileFactory {

    private DockerfileFactory() {}

    public static String forStack(String techStack) {
        if (techStack == null || techStack.isBlank()) {
            throw new IllegalArgumentException("techStack is required");
        }

        return switch (techStack.trim().toUpperCase(Locale.ROOT)) {
            case "SPRING_BOOT_MAVEN" -> """
            FROM maven:3.9-eclipse-temurin-21 AS build
            WORKDIR /app
            COPY pom.xml .
            RUN mvn -B -q -DskipTests dependency:go-offline || true
            COPY . .
            RUN mvn -B -q -DskipTests clean package
            RUN cp "$(ls target/*.jar | grep -vE -- '(-plain\\.jar|/original-)' | head -n 1)" /app/app.jar

            FROM eclipse-temurin:21-jre
            WORKDIR /app
            COPY --from=build /app/app.jar app.jar
            EXPOSE 8080
            ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
            """;

            case "SPRING_BOOT_GRADLE" -> """
            FROM gradle:8-jdk21 AS build
            WORKDIR /app
            COPY . .
            RUN gradle --no-daemon -q clean bootJar -x test
            RUN cp "$(ls build/libs/*.jar | grep -v -- '-plain.jar' | head -n 1)" /app/app.jar

            FROM eclipse-temurin:21-jre
            WORKDIR /app
            COPY --from=build /app/app.jar app.jar
            EXPOSE 8080
            ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
            """;

            case "NODE", "EXPRESS", "NODE_EXPRESS" -> """
            FROM node:22-alpine
            WORKDIR /app
            COPY package*.json ./
            RUN npm ci || npm ci --legacy-peer-deps || npm install --legacy-peer-deps
            COPY . .
            EXPOSE 3000
            CMD ["sh", "-c", "if node -e 'const p=require(`./package.json`); process.exit(p.scripts && p.scripts.start ? 0 : 1)'; then npm start; elif [ -f server.js ]; then node server.js; elif [ -f index.js ]; then node index.js; elif [ -f app.js ]; then node app.js; elif [ -f src/server.js ]; then node src/server.js; elif [ -f src/index.js ]; then node src/index.js; else echo 'No start script or entry file found' && exit 1; fi"]
            """;

            case "FASTAPI", "PYTHON_FASTAPI" -> """
            FROM python:3.12-slim
            ENV PYTHONUNBUFFERED=1
            WORKDIR /app
            COPY . .
            RUN if [ -f requirements.txt ]; then pip install --no-cache-dir -r requirements.txt; elif [ -f pyproject.toml ]; then pip install --no-cache-dir .; fi && pip install --no-cache-dir uvicorn
            EXPOSE 8000
            CMD ["sh", "-c", "if [ -f main.py ]; then exec uvicorn main:app --host 0.0.0.0 --port 8000; elif [ -f app.py ]; then exec uvicorn app:app --host 0.0.0.0 --port 8000; elif [ -f app/main.py ]; then exec uvicorn app.main:app --host 0.0.0.0 --port 8000; else echo 'No main.py or app.py found' && exit 1; fi"]
            """;

            case "FLASK", "PYTHON_FLASK" -> """
            FROM python:3.12-slim
            ENV PYTHONUNBUFFERED=1
            WORKDIR /app
            COPY . .
            RUN if [ -f requirements.txt ]; then pip install --no-cache-dir -r requirements.txt; elif [ -f pyproject.toml ]; then pip install --no-cache-dir .; fi && pip install --no-cache-dir flask
            EXPOSE 5000
            CMD ["sh", "-c", "if [ -f app.py ]; then APP=app.py; elif [ -f main.py ]; then APP=main.py; elif [ -f server.py ]; then APP=server.py; elif [ -f wsgi.py ]; then APP=wsgi.py; else echo 'No Flask entry file found' && exit 1; fi && FLASK_APP=$APP exec flask run --host=0.0.0.0 --port=5000"]
            """;

            case "DJANGO", "PYTHON_DJANGO" -> """
            FROM python:3.12-slim
            ENV PYTHONUNBUFFERED=1
            WORKDIR /app
            COPY . .
            RUN if [ -f requirements.txt ]; then pip install --no-cache-dir -r requirements.txt; elif [ -f pyproject.toml ]; then pip install --no-cache-dir .; fi
            EXPOSE 8000
            CMD ["sh", "-c", "python manage.py migrate --noinput || true; exec python manage.py runserver 0.0.0.0:8000"]
            """;

            case "REACT", "STATIC_VITE_REACT" -> """
            FROM node:22-alpine AS build
            WORKDIR /app
            COPY package*.json ./
            RUN npm ci || npm ci --legacy-peer-deps || npm install --legacy-peer-deps
            COPY . .
            RUN npm run build && mkdir -p /app/out && (cp -r dist/* /app/out/ 2>/dev/null || cp -r build/* /app/out/)

            FROM nginx:alpine
            RUN rm -rf /usr/share/nginx/html/*
            COPY --from=build /app/out /usr/share/nginx/html
            RUN printf 'server {\\n  listen 80;\\n  root /usr/share/nginx/html;\\n  index index.html;\\n  location / { try_files $uri $uri/ /index.html; }\\n}\\n' > /etc/nginx/conf.d/default.conf
            EXPOSE 80
            """;

            default -> throw new IllegalArgumentException("Unsupported techStack: " + techStack);
        };
    }
}
