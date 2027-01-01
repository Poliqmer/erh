#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf build/coretest
mkdir -p build/coretest
SOURCES=$(find src/main/java/pl/netherscout/core -name '*.java' ! -name 'TunnelRadar.java' ! -name 'FastPlace.java' ! -name 'ErrorTrap.java')
javac -encoding UTF-8 --release 21 -d build/coretest $SOURCES src/test/CoreTest.java
java -cp build/coretest CoreTest
