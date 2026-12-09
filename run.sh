#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf out
javac --release 17 -d out -cp lib/flatlaf-3.8.jar $(find src -name '*.java')
java -cp "out:lib/flatlaf-3.8.jar" equipmentdesk.Main
