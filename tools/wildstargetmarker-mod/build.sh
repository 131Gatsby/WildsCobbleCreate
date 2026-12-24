#!/bin/sh
# usage: build.sh PRISM_LIBRARIES_DIR SERVER_DIR  -> wildstargetmarker-1.2.0.jar next to this script (client-side mod).
# SERVER_DIR must contain mods/ with rctmod, rctapi, xaerominimap, architectury and balm jars, and libraries/.
set -e
here=$(cd "$(dirname "$0")" && pwd); lib=$1; server=$2
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$( (ls "$lib"/net/neoforged/neoforge/*/neoforge-*-client.jar "$lib"/net/neoforged/neoforge/*/neoforge-*-universal.jar; find "$lib/net/minecraft/client" -name '*-srg.jar'; find "$server/libraries" -name '*.jar' ! -name 'server-*'; ls "$server"/mods/rct*.jar "$server"/mods/xaerominimap*.jar "$server"/mods/architectury*.jar "$server"/mods/balm*.jar) | tr '\n' ':')
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildstargetmarker-1.2.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
