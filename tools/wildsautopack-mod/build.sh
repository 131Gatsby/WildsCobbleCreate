#!/bin/sh
# usage: build.sh PRISM_LIBRARIES_DIR SERVER_DIR  -> wildsautopack-1.0.0.jar next to this script (client-side mod)
set -e
here=$(cd "$(dirname "$0")" && pwd); lib=$1; server=$2
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$( (find "$lib/net/neoforged" "$lib/com/electronwill" "$lib/org/apache/logging" "$lib/org/slf4j" "$lib/org/ow2" "$lib/com/google" "$lib/org/jetbrains" "$lib/it/unimi" "$lib/org/lwjgl" -name '*.jar' 2>/dev/null; ls "$lib"/net/neoforged/neoforge/*/neoforge-*-client.jar "$lib"/net/neoforged/neoforge/*/neoforge-*-universal.jar; find "$lib/net/minecraft/client" -name '*-srg.jar'; find "$server/libraries" -name '*.jar' ! -name 'server-*') | tr '\n' ':')
SRG=$(find "$lib/net/minecraft/client" -name "*-srg.jar"); "$jdk/javac" -proc:none --release 21 -cp "$SRG:$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildsautopack-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
