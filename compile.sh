#!/usr/bin/env bash
# compile the project without maven
set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/src/main/java"
OUT="$ROOT/out"

echo "Compiling..."
mkdir -p "$OUT"

find "$SRC" -name "*.java" > "$ROOT/_sources.txt"
javac -d "$OUT" @"$ROOT/_sources.txt"
rm "$ROOT/_sources.txt"
echo "Compilation successful. Output: $OUT"
echo ""
echo "Run with:  java -cp out com.circuitsim.App"
