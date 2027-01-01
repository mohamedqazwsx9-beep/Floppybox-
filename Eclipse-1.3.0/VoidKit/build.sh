#!/bin/bash
set -eu
mkdir -p build dist
# A fresh compiler output directory keeps retired classes out of the JAR.
python3 - <<'PY'
from pathlib import Path
import os, subprocess, tempfile, zipfile
lib=Path(os.environ.get("LIBS","/tmp/fblibs"))
compiler=os.environ.get("ECJ","/tmp/fbecj.jar")
with tempfile.TemporaryDirectory(dir="build") as classes:
    base=Path(classes)
    subprocess.run(["java","-jar",compiler,"-21","-proc:none","-cp",os.pathsep.join(map(str,[*lib.glob("*.jar"),Path(os.environ.get("PAPI","../scratch/gemqa/papi.jar")),Path(os.environ.get("SKRIPT","../scratch/league-test/plugins/Skript.jar")),*Path("../scratch/league-test/libraries").rglob("bungeecord-chat-*.jar")])),"-d",classes,*sorted(Path("src").glob("*.java"))],check=True)
    with zipfile.ZipFile("dist/FloppyVoid.jar","w",zipfile.ZIP_DEFLATED) as f:
        f.write("plugin.yml")
        f.write("config.yml")
        for s in sorted(base.rglob("*.class")):
            f.write(s,s.relative_to(base))
PY
node arsenal.cjs
node art.cjs
node models.cjs
(cd dist && zip -qr fb_void.zip fb_void)
python3 crate.py
