#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf out
# Use the source encoding for Swing labels and messages on every platform.
javac -encoding UTF-8 --release 17 -d out -cp lib/flatlaf-3.8.jar $(find src -name '*.java')
java -cp "out:lib/flatlaf-3.8.jar" equipmentdesk.Main
