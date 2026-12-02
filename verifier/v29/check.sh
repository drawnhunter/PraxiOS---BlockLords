#!/bin/sh
set -eu
cd "$(dirname "$0")/../.."
git diff --check
if [ -z "${JAVA_HOME:-}" ]; then
    export JAVA_HOME=/tmp/jdk21
fi
export PATH="$JAVA_HOME/bin:$PATH"
java -version
./gradlew clean build --no-daemon --console=plain
"${PYTHON:-python3}" - <<'PY'
from hashlib import sha256
from pathlib import Path
import re
import xml.etree.ElementTree as ET
import zipfile

suites = [ET.parse(path).getroot() for path in Path("build/test-results/test").glob("TEST-*.xml")]
counts = {key: sum(int(suite.attrib[key]) for suite in suites) for key in ("tests", "failures", "errors", "skipped")}
assert counts == {"tests": 217, "failures": 0, "errors": 0, "skipped": 0}, counts
print("Test-XML:", counts)
for name, blocks in (("rathaus", 99), ("wohnhaus", 102)):
    directory = Path("src/main/resources/blueprints") / name
    source = (directory / "source.yml").read_text(encoding="utf-8")
    original = re.search(r"^original-sha256:\s*([0-9a-f]{64})$", source, re.MULTILINE).group(1)
    content = re.search(r"^content-sha256:\s*([0-9a-f]{64})$", source, re.MULTILINE).group(1)
    assert len(original) == 64
    assert sha256((directory / "main.schem").read_bytes()).hexdigest() == content
    assert f"expected-blocks: {blocks}" in (directory / "blueprint.yml").read_text(encoding="utf-8")
jar = Path("build/libs/BlockLords-0.3.7-alpha.1.jar")
assert jar.is_file()
with zipfile.ZipFile(jar) as archive:
    plugin = archive.read("plugin.yml").decode("utf-8")
    assert "version: 0.3.7-alpha.1" in plugin
    assert "blocklords.fawe:" in plugin and "default: op" in plugin
    assert "db/migration/V13__builder_npc.sql" in archive.namelist()
    assert "db/migration/V14__" not in "\n".join(archive.namelist())
    assert "eu/praxios/blocklords/model/BuildingBed.class" in archive.namelist()
    for name in ("rathaus", "wohnhaus"):
        for filename in ("main.schem", "blueprint.yml", "source.yml"):
            resource = f"blueprints/{name}/{filename}"
            assert archive.read(resource) == (Path("src/main/resources") / resource).read_bytes(), resource
print("V13, keine V14, FAWE-Permission, BuildingBed, Schematic-Ressourcen und Fat-JAR: OK")
PY
git diff --check
