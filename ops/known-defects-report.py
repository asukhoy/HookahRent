"""Classify the separate known-defect Surefire XML without copying raw failures."""

import argparse
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

EXPECTED = {
    ("KnownDefectsTest", "returnOfBookedRentalIs409"): ("D1", "expected: <409> but was: <404>"),
    ("KnownDefectsTest", "sanitationOfRentedKitIs409"): ("D2", "expected: <409> but was: <404>"),
    ("KnownDefectsTest", "blockedPartnerInFlightGets401"): ("D3", "expected: <401> but was: <404>"),
    ("KnownDefectsTest", "correctionOfPaidLateRentalKeepsDebtCleared"): ("D4", "the already settled late fee became a debt again ==> expected: <false> but was: <true>"),
    ("KnownDefectsTest", "unexpectedErrorIsLoggedWithStackTrace"): ("D5", "root cause is logged ==> expected: <true> but was: <false>"),
    ("ProdProfileTest", "healthAndDiscoveryRootAnswer404"): ("D7", "expected: <404> but was: <403>"),
}


def classify(case, signature, test_class, method):
    if case is None or case.find("skipped") is not None:
        return "missing_or_skipped"
    if case.find("error") is not None:
        return "test_or_environment_error"
    failure = case.find("failure")
    if failure is None:
        return "unexpected_pass"
    frame = rf"\bat ru\.dobryaki\.dymsher\.{test_class}\.{method}\("
    if (failure.get("type") == "org.opentest4j.AssertionFailedError"
            and failure.get("message", "").endswith(signature)
            and re.search(frame, failure.text or "")):
        return "expected_defect"
    return "unexpected_failure"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reports", type=Path, help="Fresh reports directory from the separate Maven command")
    parser.add_argument("maven_exit_code", type=int)
    args = parser.parse_args()

    cases = {}
    for path in args.reports.glob("TEST-*.xml"):
        # Surefire uses JUnit display names in the classname attribute.
        test_class = path.stem.removeprefix("TEST-").rsplit(".", 1)[-1]
        try:
            for case in ET.parse(path).getroot().findall("testcase"):
                method = case.get("name", "").split("(", 1)[0]
                key = (test_class, method)
                if key not in EXPECTED or key in cases:
                    raise SystemExit("Unexpected or duplicate testcase in known-defect reports")
                cases[key] = case
        except (OSError, ET.ParseError):
            raise SystemExit("Cannot read the known-defect test reports") from None

    results = {
        defect: classify(cases.get((test_class, method)), signature, test_class, method)
        for (test_class, method), (defect, signature) in EXPECTED.items()
    }
    matched = args.maven_exit_code == 1 and all(result == "expected_defect" for result in results.values())
    print(json.dumps({
        "maven_exit_code": args.maven_exit_code,
        "results": results,
        "all_expected_defects_observed": matched,
    }, indent=2))
    return int(not matched)


if __name__ == "__main__":
    raise SystemExit(main())
