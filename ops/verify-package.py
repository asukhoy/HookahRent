"""Reject packaged dependencies absent from this build's CycloneDX inventory."""
import hashlib
import json
from pathlib import Path
import zipfile

target = Path("target")
jar = target / "dymsher.jar"
bom = target / "classes/META-INF/sbom/application.cdx.json"
components = json.loads(bom.read_bytes())["components"]
known = {h["content"] for c in components for h in c["hashes"] if h["alg"] == "SHA-256"}
with zipfile.ZipFile(jar) as archive:
    libraries = [p for p in archive.namelist() if p.startswith("BOOT-INF/lib/") and p.endswith(".jar")]
    if not libraries:
        raise SystemExit("No bundled dependencies")
    for path in libraries:
        if hashlib.sha256(archive.read(path)).hexdigest() not in known:
            raise SystemExit(f"Missing or changed dependency: {path}")
print(f"{len(libraries)} packaged libraries matched {len(components)} inventoried components")
for file in (jar, bom):
    print(hashlib.sha256(file.read_bytes()).hexdigest(), file)
