#!/usr/bin/env bash
# Build and run the University ERP (macOS / Linux).
# Needs Java 17+ and the jars listed in README.md inside ./lib
set -euo pipefail
cd "$(dirname "$0")"

if [ ! -d lib ] || [ -z "$(ls lib/*.jar 2>/dev/null)" ]; then
  echo "No jars found in ./lib. See README.md, step 3." >&2
  exit 1
fi
if [ ! -f db_config.properties ]; then
  echo "Missing db_config.properties. Copy db_config.properties.example and fill it in." >&2
  exit 1
fi

rm -rf out && mkdir -p out
javac -d out -cp "lib/*" $(find src -name "*.java")
cp src/Frontend/background.png out/
echo "Build OK. Starting..."
java -cp "out:lib/*" Frontend.Main
