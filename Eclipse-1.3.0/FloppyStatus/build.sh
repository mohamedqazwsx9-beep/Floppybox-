#!/bin/bash
set -eu
mkdir -p build dist
ECJ=${ECJ:-/tmp/fbecj.jar}
LIBS=${LIBS:-/tmp/fblibs}
CP=$(find "$LIBS" -name '*.jar' -printf '%p:')
BC=${BC:-$(find ../scratch/league-test/libraries -name 'bungeecord-chat-*.jar' | head -1)}
tmp=$(mktemp -d build/classes.XXXXXX)
java -jar "$ECJ" -21 -proc:none -cp "$CP$BC" -d "$tmp" src/*.java
python3 - "$tmp" <<'PY'
from pathlib import Path
import sys,zipfile
base=Path(sys.argv[1])
with zipfile.ZipFile("dist/FloppyStatus.jar","w",zipfile.ZIP_DEFLATED) as jar:
    for f in ("plugin.yml","config.yml"):jar.write(f)
    for f in sorted(base.rglob('*.class')):jar.write(f,f.relative_to(base))
PY
java -jar "$ECJ" -21 -proc:none -cp "$tmp" -d "$tmp" test/*.java
java -ea -cp "$tmp" me.floppybox.status.ReportTest >build/test-mac
unzip -tq dist/FloppyStatus.jar
node --test test/monitor.test.mjs
