#!/usr/bin/env bash
# Build and run the Courier Service Type Selector.
# Usage:
#   ./run.sh              # console app
#   ./run.sh console      # console app
#   ./run.sh web          # web app on port 8080
#   ./run.sh web 9090     # web app on a custom port
set -euo pipefail

cd "$(dirname "$0")"

mkdir -p out
javac -d out $(find src -name "*.java")

MODE="${1:-console}"
case "$MODE" in
  console)
    java -cp out courier.Main
    ;;
  web)
    java -cp out courier.web.WebServer "${2:-8080}"
    ;;
  *)
    echo "Usage: ./run.sh [console|web] [port]" >&2
    exit 1
    ;;
esac
