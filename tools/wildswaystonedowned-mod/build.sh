#!/bin/sh
# usage: build.sh SERVER_DIR -> wildswaystonedowned-1.0.1.jar next to this script (server-side mod)
set -e
here=$(cd "$(dirname "$0")" && pwd); server=$1
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$( (find "$server/libraries" -name '*.jar'; ls "$server"/mods/incapacitated-*.jar "$server"/mods/waystones-*.jar "$server"/mods/balm-*.jar) | tr '\n' ':')
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildswaystonedowned-1.0.1.jar" -C "$tmp/classes" .
rm -rf "$tmp"
