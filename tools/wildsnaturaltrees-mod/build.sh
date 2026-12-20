#!/bin/sh
# usage: build.sh LIBDIR VEINMINER_JAR  -> wildsnaturaltrees-1.0.0.jar next to this script
# LIBDIR holds the compile-time jars (neoforge universal + server-1.21.1, FML loader, gson, slf4j, log4j-api, guava, DFU, brigadier, ...).
set -e
here=$(cd "$(dirname "$0")" && pwd); lib=$1; vm=$2
tmp=$(mktemp -d); mkdir -p "$tmp/classes"
cp=$(find "$lib" -name '*.jar' | tr '\n' ':')$vm
javac -proc:none --release 21 -cp "$cp" -d "$tmp/classes" $(find "$here/src" -name '*.java')
cp -r "$here/res/." "$tmp/classes/"
jar --create --file "$here/wildsnaturaltrees-1.0.0.jar" -C "$tmp/classes" .
rm -rf "$tmp"
