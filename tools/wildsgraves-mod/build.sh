#!/bin/sh
# usage: build.sh SERVER_DIR -> wildsgraves-1.0.0.jar next to this script (needed on server AND client)
set -e
here=$(cd "$(dirname "$0")" && pwd); server=$1
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$( (find "$server/libraries" -name '*.jar' ! -name 'server-*'; ls "$server"/mods/gravestone-*.jar "$server"/mods/accessories-*.jar) | tr '\n' ':')
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildsgraves-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
