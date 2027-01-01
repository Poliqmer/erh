#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf build/coretest
mkdir -p build/coretest
javac -encoding UTF-8 --release 21 -d build/coretest src/main/java/pl/netherscout/core/*.java src/test/CoreTest.java
java -cp build/coretest CoreTest
