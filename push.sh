#!/usr/bin/env bash
# Compile LecNote web, construit l'image et la pousse dans la registry du serveur Runtipi.
#   ./push.sh                          → registry 192.168.1.39:5000, tags :latest et :AAAAMMJJ-HHMM
#   TAG=1.1 ./push.sh                  → tag personnalisé (+ :latest)
#   REGISTRY=hote:port ./push.sh       → autre registry
#   ENGINE=docker ./push.sh            → Docker au lieu de Podman
#   SKIP_TESTS=1 ./push.sh             → sans les tests de la logique musicale
set -euo pipefail
cd "$(dirname "$0")"

REGISTRY="${REGISTRY:-192.168.1.39:5000}"
PLATFORM="${PLATFORM:-linux/amd64}"
TAG="${TAG:-$(date +%Y%m%d-%H%M)}"
TLS_VERIFY="${TLS_VERIFY:-false}"
ENGINE="${ENGINE:-$(command -v podman >/dev/null && echo podman || echo docker)}"
IMAGE="$REGISTRY/lecnote"

if [ -z "${SKIP_TESTS:-}" ]; then
  echo "▶ Tests"
  ./gradlew --console=plain -q :core:jvmTest
fi
echo "▶ Compilation Kotlin/Wasm"
./gradlew --console=plain -q :app:wasmJsBrowserDistribution

build_opts=(--platform "$PLATFORM" -t "$IMAGE:$TAG" -t "$IMAGE:latest")
push_opts=()
if [ "$ENGINE" = podman ]; then
  build_opts+=(--format docker)            # conserve le HEALTHCHECK
  push_opts+=(--tls-verify="$TLS_VERIFY")  # registry HTTP sur le réseau local
fi

echo "▶ Image $IMAGE:$TAG ($PLATFORM, $ENGINE)"
"$ENGINE" build "${build_opts[@]}" .

echo "▶ Push vers $REGISTRY"
"$ENGINE" push "${push_opts[@]}" "$IMAGE:$TAG"
"$ENGINE" push "${push_opts[@]}" "$IMAGE:latest"

echo "✅ Poussé : $IMAGE:$TAG"
echo "   Dans Runtipi : redémarrer l'app LecNote (force_pull récupère la nouvelle :latest)"
