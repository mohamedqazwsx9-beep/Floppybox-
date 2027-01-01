#!/bin/bash
set -eu
bash build.sh
mkdir -p build/tests
java -jar "${ECJ:-/tmp/fbecj.jar}" -21 -proc:none -cp dist/FloppyVoid.jar -d build/tests test/*.java
java -ea -cp dist/FloppyVoid.jar:build/tests me.floppybox.voidkit.GeometryTest
java -ea -cp dist/FloppyVoid.jar:build/tests me.floppybox.voidkit.ArmorPoseTest
node test/check.cjs
unzip -tq dist/FloppyVoid.jar
unzip -tq dist/fb_void.zip

python3 test/check_crate.py

python3 test/catalog.py
