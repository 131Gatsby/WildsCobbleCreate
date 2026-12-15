#!/bin/sh
# usage: build.sh SERVER_DIR   -> wildsaggro-1.0.0.jar next to this script
# SERVER_DIR needs libraries/ and mods/ (Cobblemon and Fight or Flight jars are compiled against).
set -e
here=$(cd "$(dirname "$0")" && pwd); server=$1
jdk=${JDK_BIN:-$(dirname "$(command -v javac)")}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$(find "$server/libraries" "$server/mods" \( -name '*.jar' -a \( -path '*/libraries/*' -o -iname 'Cobblemon-neoforge*' -o -iname 'fightorflight-neoforge*' \) \) | tr '\n' ':')
# Cobblemon's Kotlin classes need the Kotlin stdlib, which Kotlin for Forge carries inside itself
unzip -qjo "$(ls "$server"/mods/kotlinforforge-*.jar | head -1)" 'META-INF/jarjar/kotlin-stdlib-*.jar' -d "$tmp/kt"
cp="$cp$(ls "$tmp"/kt/kotlin-stdlib-2*.jar | head -1)"
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildsaggro-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
