"""Exercise the real jq gate with disposable, synthetic Trivy reports."""

import json
from pathlib import Path
import shutil
import subprocess
import tempfile

gate = Path(__file__).with_name("check-scans.sh").resolve()
classes = {"sca": "lang-pkgs", "image": "os-pkgs"}


def report(report_class, **overrides):
    result = {"Class": report_class, "Packages": [{"ID": "fixture@1"}], **overrides}
    return json.dumps({"Results": [result]})


def run_case(name, report_name=None, fixture=None):
    with tempfile.TemporaryDirectory() as directory:
        target = Path(directory) / "target"
        target.mkdir()
        for kind, report_class in classes.items():
            payload = fixture if kind == report_name else report(report_class)
            if payload is not None:
                (target / f"{kind}.json").write_text(payload, encoding="utf-8")
        result = subprocess.run(["sh", str(gate)], cwd=directory, capture_output=True, text=True)
        if report_name is None:
            expected = (0,)
        else:
            # jq uses 1 for false and 2 when a report cannot be opened.
            expected = (2,) if fixture is None else (1,)
        if result.returncode not in expected:
            raise SystemExit(f"FAIL {name}: exit {result.returncode}\n{result.stdout}{result.stderr}")
        print(f"PASS {name}: exit {result.returncode}")


if __name__ == "__main__":
    for tool in ("sh", "jq"):
        if not shutil.which(tool):
            raise SystemExit(f"Required for the test: {tool}")
    run_case("valid reports without findings")
    for name, report_class in classes.items():
        fixtures = {
            "missing file": None,
            "empty file": "",
            "empty JSON object": "{}",
            "wrong class": report("other"),
            "no packages": report(report_class, Packages=[]),
            "invalid package list": report(report_class, Packages="fixture"),
            "invalid package entry": report(report_class, Packages=[{}]),
            "invalid vulnerabilities": report(report_class, Vulnerabilities={}),
            "High": report(report_class, Vulnerabilities=[{"Severity": "HIGH"}]),
            "Critical": report(report_class, Vulnerabilities=[{"Severity": "CRITICAL"}]),
        }
        for label, fixture in fixtures.items():
            run_case(f"{name}: {label}", name, fixture)
