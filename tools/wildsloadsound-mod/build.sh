#!/bin/sh
# usage: build.sh PRISM_LIBRARIES_DIR -> wildsloadsound-2.1.0.jar next to this script (client-side early library)
set -e
here=$(cd "$(dirname "$0")" && pwd); lib=$1
jdk=${JDK_BIN:-/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin}
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp="$(find "$lib/net/neoforged/fancymodloader/loader" -name "loader-*.jar" | head -1):$(find "$lib/com/electronwill" -name "*.jar" | tr "\n" ":")"
"$jdk/javac" -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
printf 'Manifest-Version: 1.0\nFMLModType: LIBRARY\nAutomatic-Module-Name: wildsloadsound\n' > "$tmp/mf"
"$jdk/jar" --create --file "$here/wildsloadsound-2.1.0.jar" --manifest "$tmp/mf" -C "$tmp/classes" .
rm -rf "$tmp"
