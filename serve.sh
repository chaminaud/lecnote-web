#!/usr/bin/env bash
# Construit (si besoin) et sert LecNote web sur http://localhost:8090
set -e
cd "$(dirname "$0")"
DIST=app/build/dist/wasmJs/productionExecutable
if [ "$1" = "--build" ] || [ ! -f "$DIST/index.html" ]; then
  ./gradlew --console=plain :app:wasmJsBrowserDistribution
fi
echo "LecNote : http://localhost:8090"
exec python3 -m http.server 8090 --bind 127.0.0.1 --directory "$DIST"
