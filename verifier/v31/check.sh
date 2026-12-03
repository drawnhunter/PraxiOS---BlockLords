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
assert counts == {"tests": 234, "failures": 0, "errors": 0, "skipped": 0}, counts
print("Test-XML:", counts)
expected = {
    "rathaus": 485, "wohnhaus": 244, "bauhuette": 258, "farm": 288, "farm_ii": 498,
    "mine": 220, "mine_ii": 280, "lagerhaus": 295, "bibliothek": 455, "wohnhaus_ii": 392,
}
for name, blocks in expected.items():
    directory = Path("src/main/resources/blueprints") / name
    source = (directory / "source.yml").read_text(encoding="utf-8")
    original = re.search(r"^original-sha256:\s*([0-9a-f]{64})$", source, re.MULTILINE).group(1)
    content = re.search(r"^content-sha256:\s*([0-9a-f]{64})$", source, re.MULTILINE).group(1)
    assert len(original) == 64
    assert sha256((directory / "main.schem").read_bytes()).hexdigest() == content
    blueprint = (directory / "blueprint.yml").read_text(encoding="utf-8")
    assert "version: alexander-2026-12-02-v1" in blueprint
    assert f"expected-blocks: {blocks}" in blueprint
jar = Path("build/libs/BlockLords-0.3.8-alpha.2.jar")
assert jar.is_file()
with zipfile.ZipFile(jar) as archive:
    plugin = archive.read("plugin.yml").decode("utf-8")
    assert "version: 0.3.8-alpha.2" in plugin
    assert "blocklords.fawe:" in plugin and "default: op" in plugin
    assert "db/migration/V14__versioned_blueprints.sql" in archive.namelist()
    assert "db/migration/V15__" not in "\n".join(archive.namelist())
    assert "eu/praxios/blocklords/model/BlueprintMetadata.class" in archive.namelist()
    for name in expected:
        for filename in ("main.schem", "blueprint.yml", "source.yml"):
            resource = f"blueprints/{name}/{filename}"
            assert archive.read(resource) == (Path("src/main/resources") / resource).read_bytes(), resource
print("V14 ohne V15, FAWE-Permission, zehn Schematics und Fat-JAR: OK")
print("JAR-SHA256:", sha256(jar.read_bytes()).hexdigest())
PY
git diff --check
