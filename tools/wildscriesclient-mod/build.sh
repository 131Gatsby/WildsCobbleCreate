#!/bin/sh
# usage: build.sh PRISM_DIR   -> wildscriesclient-1.0.0.jar next to this script
# PRISM_DIR is a Prism data dir that has libraries/ (the NeoForge client + Minecraft client jars are compiled against);
# COBBLE_JAR = a Cobblemon NeoForge jar, KOTLIN_JAR = Kotlin for Forge jar (default: the ones in the staging server mods/).
set -e
here=$(cd "$(dirname "$0")" && pwd); prism=$1
srv=${SERVER_DIR:-/home/billy/Projects/wildlands-server/server}
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
cobble=${COBBLE_JAR:-$(ls "$srv"/mods/Cobblemon-neoforge*.jar | head -1)}
kfor=${KOTLIN_JAR:-$(ls "$srv"/mods/kotlinforforge-*.jar | head -1)}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
unzip -qjo "$kfor" 'META-INF/jarjar/kotlin-stdlib-*.jar' -d "$tmp/kt"
cp="$prism/libraries/net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar:$prism/libraries/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-client.jar:$cobble:$(ls "$tmp"/kt/kotlin-stdlib-2*.jar | head -1):$(find "$prism/libraries" -name '*.jar' ! -path '*/net/minecraft/client/*' ! -name 'neoforge-*-client.jar' | tr '\n' ':')"
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wildscriesclient-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
