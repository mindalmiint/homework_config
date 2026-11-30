#!/usr/bin/env bash
set -eu

root=$(cd -- "$(dirname -- "$0")" && pwd)
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT

javac --release 17 -encoding UTF-8 -d "$classes" "$root"/src/translator/*.java
java -cp "$classes" translator.Main "$@"