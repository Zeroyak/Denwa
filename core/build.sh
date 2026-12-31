#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build
classes=$(mktemp -d "$PWD/build/classes.XXXXXX")
trap 'rm -rf "$classes"' EXIT
javac --release 8 -encoding UTF-8 -classpath "$classes" -d "$classes" src/main/java/jp/denwa/miccheck/*.java
jar cf "$classes.jar" -C "$classes" .
mv "$classes.jar" build/denwa-core.jar
