#!/usr/bin/env bash
set -euo pipefail

MANIFEST="${1:-gitops/deployment.yaml}"
CONTAINER_NAME="code212-recette"
HOST_PORT="18080"

IMAGE_REF=$(awk '/image:/ {print $2; exit}' "$MANIFEST")
APP_VER=$(awk '/name: APP_VERSION/{getline; gsub(/"/,"",$2); print $2; exit}' "$MANIFEST")
DELAY_MS=$(awk '/name: SIMULATED_DELAY_MS/{getline; gsub(/"/,"",$2); print $2; exit}' "$MANIFEST")

if [[ "$IMAGE_REF" != *"@sha256:"* ]]; then
  echo "ERREUR GitOps : l'image doit etre epinglee par digest (@sha256:...), trouve : $IMAGE_REF" >&2
  exit 1
fi

echo "=== Reconciliateur GitOps local ==="
echo "Manifeste  : ${MANIFEST} (Git SHA=$(git rev-parse --short HEAD))"
echo "Image      : ${IMAGE_REF}"
echo "Version    : ${APP_VER} | SIMULATED_DELAY_MS=${DELAY_MS}"

docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1 || true
docker pull "$IMAGE_REF" >/dev/null
docker run -d --name "$CONTAINER_NAME" -p "${HOST_PORT}:8080" \
  -e "APP_VERSION=${APP_VER}" \
  -e "SIMULATED_DELAY_MS=${DELAY_MS}" \
  "$IMAGE_REF" >/dev/null

for i in $(seq 1 15); do
  CODE=$(curl -s -o /tmp/health_body.txt -w "%{http_code}" "http://127.0.0.1:${HOST_PORT}/health" || true)
  if [ "$CODE" = "200" ]; then
    BODY=$(cat /tmp/health_body.txt)
    RUNNING_IMG=$(docker inspect --format='{{.Config.Image}}' "$CONTAINER_NAME")
    echo "Healthcheck OK (tentative ${i}) : HTTP ${CODE} | body=${BODY}"
    echo "Conteneur actif (${CONTAINER_NAME}) : ${RUNNING_IMG}"
    exit 0
  fi
  sleep 1
done

echo "ECHEC Healthcheck apres 15 tentatives" >&2
docker logs "$CONTAINER_NAME" >&2 || true
exit 1
