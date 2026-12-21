# syntax=docker/dockerfile:1
# LecNote web : fichiers Kotlin/Wasm déjà compilés (./push.sh lance la compilation), servis par nginx.
FROM docker.io/library/nginx:1.29-alpine
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY app/build/dist/wasmJs/productionExecutable /usr/share/nginx/html
RUN rm -f /usr/share/nginx/html/*.map
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s CMD wget -qO- http://127.0.0.1:8080/ >/dev/null || exit 1
