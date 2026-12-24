#!/bin/sh
# usage: build.sh  -> wilds-servicesfix-1.0.0.jar next to this script (CLIENT mod; compiles against the Prism client libraries)
set -e
here=$(cd "$(dirname "$0")" && pwd)
lib=${LIBS:-/home/billy/.local/share/PrismLauncher/libraries}
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$(find "$lib/net/fabricmc/sponge-mixin" "$lib/org/ow2/asm/asm-tree" "$lib/org/ow2/asm/asm" "$lib/net/neoforged/fancymodloader/loader" "$lib/net/neoforged/mergetool" -name '*.jar' | tr '\n' ':')
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
"$jdk/jar" --create --file "$here/wilds-servicesfix-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
