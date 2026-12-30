#!/bin/sh
# usage: build.sh PRISM_DIR   -> wildswaystonelevels-1.0.0.jar next to this script (client-only NeoForge mod)
# PRISM_DIR is a Prism data dir with libraries/ (Minecraft + NeoForge client jars); WAYSTONES_JAR defaults to the one in the staging server mods/.
set -e
here=$(cd "$(dirname "$0")" && pwd); prism=$1
srv=${SERVER_DIR:-/home/billy/Projects/wildlands-server/server}
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
way=${WAYSTONES_JAR:-$(ls "$srv"/mods/waystones-neoforge-*.jar | head -1)}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp="$way:$(find "$prism/libraries" -name '*.jar' ! -name '*installer*' ! -name '*-slim.jar' ! -name '*-extra.jar' ! -name 'minecraft-1.21.1-client.jar' | tr '\n' ':')"
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildswaystonelevels-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
