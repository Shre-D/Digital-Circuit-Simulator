#!/usr/bin/env bash

set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
bash "$ROOT/compile.sh"
java -cp "$ROOT/out" com.circuitsim.App
