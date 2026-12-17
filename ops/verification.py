"""Collect safe, versioned evidence from the server-verification job."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

TARGET = Path("target")
STAGES = {
    "checkout": ("Checkout", ()),
    "java": ("Set up Java", ()),
    "maven": ("Maven verify", ("surefire-reports/*.txt", "site/jacoco/jacoco.xml", "site/jacoco/jacoco.csv")),
    "tests": ("Test and coverage evidence", ()),
    "sast": ("SpotBugs", ("spotbugsXml.xml",)),
    "package": ("JAR and SBOM", ("package.txt", "bom.json")),
    "image": ("Verified image", ("image-id.txt",)),
    "export": ("Image export for Trivy", ()),
    "history": ("Gitleaks history", ("history.json",)),
    "source": ("Gitleaks src", ("source.json",)),
    "sca": ("Trivy dependencies", ("sca.json",)),
    "os_scan": ("Trivy OS packages", ("image.json",)),
    "gate_test": ("Scan gate self-test", ("scan-gate-test.txt",)),
    "gate": ("Severity gate", ("sca.json", "image.json")),
    "prod": ("Production smoke test", ("prod.txt",)),
}


def surefire():
    totals = dict.fromkeys(("tests", "failures", "errors", "skipped"), 0)
    for path in sorted(TARGET.glob("surefire-reports/TEST-*.xml")):
        report = ET.parse(path).getroot()
        if report.tag != "testsuite":
            raise ValueError("invalid Surefire suite")
        counts = {key: int(report.attrib[key]) for key in totals}
        if min(counts.values()) < 0 or sum(counts[key] for key in ("failures", "errors", "skipped")) > counts["tests"]:
            raise ValueError("invalid Surefire counters")
        for key, value in counts.items():
            totals[key] += value
    totals["executed"] = totals["tests"] - totals["skipped"]
    if not totals["executed"]:
        raise ValueError("no executed Surefire tests")
    return totals


def coverage():
    report = ET.parse(TARGET / "site/jacoco/jacoco.xml").getroot()
    counts = {}
    for kind in ("LINE", "BRANCH"):
        counter = report.find(f"./counter[@type='{kind}']")
        if report.tag != "report" or counter is None:
            raise ValueError("missing JaCoCo root counter")
        covered, missed = (int(counter.attrib[key]) for key in ("covered", "missed"))
        if min(covered, missed) < 0 or not covered + missed:
            raise ValueError("invalid JaCoCo counters")
        counts[kind.lower()] = {
            "covered": covered, "total": covered + missed,
            "percent": round(100 * covered / (covered + missed), 2),
        }
    return counts


def measure():
    measurements, problems = {}, []
    for name, read in (("surefire", surefire), ("jacoco", coverage)):
        try:
            measurements[name] = read()
        except (OSError, ET.ParseError, KeyError, ValueError):
            problems.append(f"{name}: missing, invalid or empty report")
    tests = measurements.get("surefire")
    if tests and (tests["failures"] or tests["errors"]):
        problems.append("surefire: tests failed")
    return measurements, problems


def first_line(*args):
    try:
        result = subprocess.run(args, text=True, capture_output=True, timeout=10, check=True)
        output = (result.stdout or result.stderr).strip().splitlines()
        return re.sub(r"\x1b\[[0-9;]*m", "", output[0]) if output else None
    except (OSError, subprocess.SubprocessError):
        return None


def hash_file(path):
    if path.is_file() and path.stat().st_size:
        with path.open("rb") as stream:
            return hashlib.file_digest(stream, "sha256").hexdigest()
    return None


def write_summary(measurements, problems):
    env = os.environ
    outcomes = json.loads(env.get("VERIFICATION_OUTCOMES", "{}"))
    stages = {
        key: {
            "name": name,
            "status": outcomes.get(key) or "skipped",
            "reports": [
                path.as_posix()
                for pattern in patterns for path in sorted(TARGET.glob(pattern))
                if path.is_file() and path.stat().st_size
            ],
        }
        for key, (name, patterns) in STAGES.items()
    }
    stages.update({
        "known_defects": {"name": "Known defects (separate run)", "status": "skipped", "reports": []},
        "dast": {"name": "Passive DAST (separate run)", "status": "skipped", "reports": []},
    })
    run_url = None
    if env.get("GITHUB_RUN_ID"):
        run_url = f'{env["GITHUB_SERVER_URL"]}/{env["GITHUB_REPOSITORY"]}/actions/runs/{env["GITHUB_RUN_ID"]}'
    pr_head = None
    if env.get("GITHUB_EVENT_NAME") == "pull_request":
        event = json.loads(Path(env["GITHUB_EVENT_PATH"]).read_bytes())
        pr_head = event["pull_request"]["head"]["sha"]

    postgres = env.get("POSTGRES_CONTAINER_ID")
    tools = {
        "java": first_line("java", "-version"),
        "maven": first_line("mvn", "--version"),
        "python": first_line("python3", "--version"),
        "docker": first_line("docker", "--version"),
        "compose": first_line("docker", "compose", "version", "--short"),
        "git": first_line("git", "--version"),
        "jq": first_line("jq", "--version"),
        "postgres_image": first_line("docker", "inspect", "--format", "{{.Config.Image}}", postgres) if postgres else None,
        "gitleaks_image": env.get("GITLEAKS_IMAGE"),
        "trivy_image": env.get("TRIVY_IMAGE"),
        "spotbugs_plugin": env.get("SPOTBUGS_VERSION"),
    }
    pom = ET.parse("pom.xml").getroot()
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    tools["jacoco_plugin"] = pom.findtext("m:properties/m:jacoco.version", namespaces=ns)
    tools["cyclonedx_plugin"] = pom.findtext(
        ".//m:plugin[m:artifactId='cyclonedx-maven-plugin']/m:version", namespaces=ns
    )
    excluded = pom.findtext("m:properties/m:test.excludedGroups", namespaces=ns)

    image = TARGET / "image-id.txt"
    image_id = image.read_text().strip() if image.is_file() else None
    prod = TARGET / "prod.txt"
    evidence = {
        "checkout_sha": first_line("git", "rev-parse", "HEAD"),
        "pr_head_sha": pr_head,
        "run_url": run_url,
        "run_attempt": env.get("GITHUB_RUN_ATTEMPT"),
        "tools": tools,
        "jar_sha256": hash_file(TARGET / "dymsher.jar"),
        "sbom_sha256": hash_file(TARGET / "bom.json"),
        "image_id": image_id,
        "stages": stages,
        "excluded_test_groups": excluded,
        "measurements": measurements,
        "report_problems": problems,
        "prod_summary": prod.read_text().strip() if stages["prod"]["status"] == "success" and prod.is_file() else None,
    }
    TARGET.mkdir(exist_ok=True)
    (TARGET / "verification.json").write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    lines = ["## Server verification", ""]
    for label, key in (
        ("Checkout", "checkout_sha"), ("PR head", "pr_head_sha"), ("Run", "run_url"),
        ("Attempt", "run_attempt"), ("JAR SHA-256", "jar_sha256"),
        ("SBOM SHA-256", "sbom_sha256"), ("Image ID", "image_id"),
        ("Excluded test tag", "excluded_test_groups"),
    ):
        lines.append(f"- **{label}** {evidence[key] or '—'}")
    lines += ["", "| Stage | Outcome | Available reports |", "| --- | --- | --- |"]
    for stage in stages.values():
        reports = ", ".join(f"`{path}`" for path in stage["reports"])
        lines.append(f"| {stage['name']} | {stage['status']} | {reports or '—'} |")
    lines += ["", "Full metadata and tool versions are in `target/verification.json`."]
    if "surefire" in measurements:
        counts = measurements["surefire"]
        lines.append(f"- Surefire: {counts['executed']} executed, {counts['failures']} failures, "
                     f"{counts['errors']} errors, {counts['skipped']} skipped.")
    for kind, counts in measurements.get("jacoco", {}).items():
        lines.append(f"- JaCoCo {kind}: {counts['covered']}/{counts['total']} ({counts['percent']}%).")
    lines.extend(f"- {problem}" for problem in problems)
    if evidence["prod_summary"]:
        lines.append(f"- {evidence['prod_summary']}")
    lines += ["", "<details><summary>Tool versions and pinned images</summary>", "",
              "| Tool | Version or image |", "| --- | --- |"]
    for tool, version in tools.items():
        lines.append(f"| {tool} | `{version}` |" if version else f"| {tool} | — |")
    lines += ["", "</details>"]
    if env.get("GITHUB_STEP_SUMMARY"):
        with open(env["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            summary.write("\n".join(lines) + "\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("check-tests", "summary"))
    args = parser.parse_args()
    measurements, problems = measure()
    if args.command == "summary":
        write_summary(measurements, problems)
    elif problems:
        raise SystemExit("\n".join(problems))
    else:
        print(json.dumps(measurements, indent=2))


if __name__ == "__main__":
    main()
