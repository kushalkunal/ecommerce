# ============================================================
#  Stage 1 — BUILD
# ============================================================
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /app

COPY ../pom.xml .
RUN mvn dependency:go-offline -B

COPY ../src ./src
RUN mvn clean package -DskipTests -B

# ============================================================
#  Stage 2 — RUNTIME
# ============================================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user (good practice)
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy jar
COPY --from=builder /app/target/ecommerce-platform-1.0.0.jar app.jar

# Set ownership
RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

# 🚀 START APP
ENTRYPOINT ["java","-jar","app.jar"]