#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out
javac -d out -sourcepath src $(find src -name "*.java")
exec java -cp out borrowbox.Main
