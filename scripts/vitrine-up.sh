#!/usr/bin/env bash
# Expose la gateway (8090) et Keycloak (8180) locales sur le VPS via un tunnel SSH inverse.
# Reconnexion automatique. Arrêt : Ctrl+C.
HOST=62.171.144.139; PORT=2217; USER_VPS=paulo
while true; do
  ssh -N -o ServerAliveInterval=30 -o ServerAliveCountMax=3 -o ExitOnForwardFailure=yes \
    -p "$PORT" \
    -R 127.0.0.1:18090:localhost:8090 \
    -R 127.0.0.1:18180:localhost:8180 \
    "$USER_VPS@$HOST"
  echo "Tunnel coupé, reconnexion dans 5 s..."; sleep 5
done
