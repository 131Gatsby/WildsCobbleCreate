#!/bin/sh
# usage: build.sh SERVER_DIR  -> wildspumpkinheads-1.0.0.jar next to this script (server-side NeoForge mod)
# env JDK_BIN = dir with javac and jar (JDK 21)
set -e
here=$(cd "$(dirname "$0")" && pwd); server=$1
jdk=${JDK_BIN:-$(dirname "$(command -v javac)")}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
SRG=$(find "$server/libraries/net/minecraft/server" -name '*-srg.jar' | head -1)
cp=$(find "$server/libraries" -name "*.jar" ! -name "server-*" ! -name "youer*" | tr "\n" ":")
"$jdk/javac" -proc:none --release 21 -cp "$SRG:$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildspumpkinheads-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
