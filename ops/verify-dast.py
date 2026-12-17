"""Run the loopback dev role test through a disposable, passive ZAP proxy."""

import argparse
from collections import Counter
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import tempfile
import time
import urllib.parse
import urllib.request

PROXY = "http://127.0.0.1:18652"
TEST = "ServerTest#roles"
REPORT = Path("target/zap-passive.json")
PUBLIC = {"/api/points", "/api/tariffs"}
PROTECTED = {"/api/rentals": "client", "/api/partner/kits": "partner", "/api/admin/accounts": "admin"}
ROUTES = PUBLIC | PROTECTED.keys() | {"/api/auth/login", "/api/auth/register", "/api/auth/me"}


def zap_api(key, component, operation, **params):
    kind = "action" if operation == "setMode" else "view"
    query = urllib.parse.urlencode(params)
    request = urllib.request.Request(
        f"{PROXY}/JSON/{component}/{kind}/{operation}/?{query}",
        headers={"X-ZAP-API-Key": key},
    )
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    with opener.open(request, timeout=5) as response:
        return json.load(response)


def wait_for_zap(process, key):
    deadline = time.monotonic() + 60
    while time.monotonic() < deadline and process.poll() is None:
        try:
            return zap_api(key, "core", "version")["version"]
        except (OSError, ValueError):
            time.sleep(1)
    raise RuntimeError("ZAP did not start on the dedicated loopback proxy port")


def wait_for_passive_scan(key):
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        if int(zap_api(key, "pscan", "recordsToScan")["recordsToScan"]) == 0:
            return
        time.sleep(1)
    raise RuntimeError("ZAP's passive queue did not drain")


def observations(messages):
    observed = []
    origins = set()
    for message in messages:
        headers = message["requestHeader"]
        method, url, _ = headers.splitlines()[0].split(" ", 2)
        route = urllib.parse.urlsplit(url)
        if route.scheme != "http" or route.hostname != "127.0.0.1" or not route.port:
            raise RuntimeError("ZAP observed traffic outside the loopback application")
        if route.port == 18652 and route.path.startswith("/JSON/"):
            continue  # ZAP's local control requests are outside the application evidence.
        status_match = re.match(r"HTTP/\S+ (\d{3})\b", message["responseHeader"])
        if status_match is None:
            continue
        origins.add(f"http://127.0.0.1:{route.port}")
        if route.path not in ROUTES:
            raise RuntimeError("ZAP observed traffic outside the role test")
        status = int(status_match[1])
        role = None
        if status == 200 and method == "GET" and route.path in PROTECTED:
            role = PROTECTED[route.path]
            if role == "partner" and re.search(r"^X-Point-Code:", headers, re.I | re.M):
                role = "admin"
        if method == "GET" and route.path in PUBLIC:
            role = "anonymous"
        observed.append({
            "message_id": int(message["id"]), "method": method, "path": route.path,
            "status": status, "role": role,
        })
    if len(origins) != 1 or not observed:
        raise RuntimeError("No HTTP evidence for a single application instance")
    return observed, origins.pop()


def passive_report(key, version, revision, source_diff, test_status):
    wait_for_passive_scan(key)
    total = int(zap_api(key, "core", "numberOfMessages")["numberOfMessages"])
    if total == 0:
        raise RuntimeError("ZAP observed zero messages")
    messages = zap_api(key, "core", "messages", start=0, count=total)["messages"]
    if len(messages) != total:
        raise RuntimeError("Incomplete ZAP message history")
    observed, origin = observations(messages)
    alerts = zap_api(key, "core", "alerts", baseurl=origin)["alerts"]
    known_risks = {"Informational", "Low", "Medium", "High"}
    known_confidence = {"False Positive", "Low", "Medium", "High", "Confirmed"}
    signals = Counter(
        (int(alert["pluginId"]),
         alert["risk"] if alert["risk"] in known_risks else "Unknown",
         alert["confidence"] if alert["confidence"] in known_confidence else "Unknown")
        for alert in alerts
    )
    expected = {("GET", path, 200, "anonymous") for path in PUBLIC}
    for path, role in PROTECTED.items():
        expected.update({("GET", path, 200, role), ("GET", path, 401, None), ("GET", path, 403, None)})
    actual = {(row["method"], row["path"], row["status"], row["role"]) for row in observed}
    # Role attribution relies on the passing test, which is the only traffic source.
    missing = expected - actual
    passed = test_status == 0 and not missing
    return {
        "status": "success" if passed else "failure",
        "checkout_sha": revision,
        "source_and_test_diff_sha256": hashlib.sha256(source_diff).hexdigest() if source_diff else None,
        "zap_version": version,
        "scan": "passive",
        "spring_profile": "dev",
        "test": TEST,
        "test_exit_code": test_status,
        "scope": origin,
        "proxy_messages": total,
        "application_responses": len(observed),
        "pending_passive_records": 0,
        "observations": observed,
        "missing_expected_observations": sorted(missing),
        "signals": [
            {"plugin_id": plugin, "risk": risk, "confidence": confidence, "count": count}
            for (plugin, risk, confidence), count in sorted(signals.items())
        ],
        "limitations": [
            "Roles derive from the assertions of ServerTest#roles.",
            "Random-port SpringBootTest with synthetic accounts and a disposable PostgreSQL schema.",
            "Coverage is limited to the observed dev API routes. The production image has separate smoke tests.",
        ],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("zap_jar", type=Path, help="Path to the official ZAP 2.17.1 distribution's JAR")
    args = parser.parse_args()
    REPORT.unlink(missing_ok=True)
    if not args.zap_jar.is_file():
        parser.error("ZAP JAR is missing")
    maven = shutil.which("mvn.cmd" if os.name == "nt" else "mvn")
    if not maven:
        parser.error("Maven is missing from PATH")
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    source_diff = subprocess.check_output(["git", "diff", "HEAD", "--", "src", "pom.xml"])
    key = secrets.token_hex(24)
    with tempfile.TemporaryDirectory(prefix="hookahrent-zap-") as home:
        process = subprocess.Popen(
            ["java", "-jar", str(args.zap_jar.resolve()), "-daemon", "-host", "127.0.0.1",
             "-port", "18652", "-dir", home, "-config", f"api.key={key}",
             "-config", "autoupdate.checkOnStart=false"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        )
        try:
            version = wait_for_zap(process, key)
            zap_api(key, "core", "setMode", mode="safe")
            if zap_api(key, "core", "mode")["mode"].lower() != "safe":
                raise RuntimeError("Cannot confirm ZAP safe mode")
            command = [maven, "-B", "-ntp", "-DlocalZap=true", f"-Dtest={TEST}",
                       "-Dtest.reportsDirectory=target/surefire-dast", "test"]
            # The test fixtures use synthetic credentials. Keep proxy messages in memory only.
            test_status = subprocess.run(command, timeout=600).returncode
            evidence = passive_report(key, version, revision, source_diff, test_status)
        finally:
            process.terminate()
            process.wait(timeout=15)
    REPORT.parent.mkdir(exist_ok=True)
    REPORT.write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    print(f"ZAP {version}: {evidence['proxy_messages']} messages, queue empty, {evidence['status']}. {REPORT}")
    return int(evidence["status"] != "success")


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, KeyError, ValueError, subprocess.SubprocessError):
        raise SystemExit("DAST failed while obtaining local test or ZAP evidence") from None
    except RuntimeError as exc:
        raise SystemExit(str(exc)) from None
