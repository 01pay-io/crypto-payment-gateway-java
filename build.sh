#!/bin/sh
# Builds onepay-sdk-1.6.0.jar: Java 11 bytecode, a fixed date, the same file every time. Run: sh build.sh
set -eu
cd "$(dirname "$0")"
docker run --rm -v "$PWD:/j:ro" eclipse-temurin:21-jdk sh -c 'mkdir -p /tmp/o && javac -Xlint:all -Werror --release 11 -encoding UTF-8 -g:source,lines -d /tmp/o $(find /j/src -name "*.java" | sort) && printf "Implementation-Title: 01Pay SDK\nImplementation-Version: 1.6.0\nAutomatic-Module-Name: io.onepay\n" > /tmp/m && jar --create --file /tmp/x.jar --manifest /tmp/m --date 2026-12-26T00:00:00Z -C /tmp/o . && cat /tmp/x.jar' > onepay-sdk-1.6.0.jar
