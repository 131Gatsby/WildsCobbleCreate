#!/bin/bash
# usage: build.sh [errors-only]  -> compiles into build/classes, jar into build/cobblemon_farmers-<ver>.jar
set -e
here=$(cd "$(dirname "$0")" && pwd); cd "$here"
. ./cp.sh
rm -rf build/classes; mkdir -p build/classes
"$JDK/javac" -proc:none --release 21 -Xmaxerrs 400 -cp "$CP" -d build/classes $(find src/main/java -name '*.java') 2>&1 | grep -v "^Note:" > build/javac.log || true
n=$(grep -c "error:" build/javac.log || true)
echo "errors: $n"
if [ "$n" != "0" ]; then exit 1; fi
cp -r src/main/resources/. build/classes/
ver=$(grep -oP 'version = "\K[^"]+' src/main/resources/META-INF/neoforge.mods.toml | head -1)
"$JDK/jar" --create --file "build/cobblemon_farmers-$ver.jar" -C build/classes .
echo "built build/cobblemon_farmers-$ver.jar"
