#!/bin/bash
# ================================================================
#  build-and-push.sh
#  Build and push Docker image to Docker Hub
# ================================================================

set -e

# Load env
source .env

echo "======================================="
echo " Building & Pushing Docker Image"
echo " User: $DOCKER_USERNAME"
echo " Version: $APP_VERSION"
echo "======================================="

# Login
echo "[1] Docker login"
docker login

# Build
echo "[2] Building image..."
docker build \
  -t $DOCKER_USERNAME/ecommerce-app:$APP_VERSION \
  -t $DOCKER_USERNAME/ecommerce-app:latest \
  .

# Push
echo "[3] Pushing image..."
docker push $DOCKER_USERNAME/ecommerce-app:$APP_VERSION
docker push $DOCKER_USERNAME/ecommerce-app:latest

echo "======================================="
echo " Image pushed successfully!"
echo "======================================="