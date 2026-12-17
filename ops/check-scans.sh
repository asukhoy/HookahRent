#!/bin/sh
set -eu
# An absent, empty or unrelated report must not pass the severity gate.
for report in sca image; do
    case "$report" in
        sca) class=lang-pkgs ;;
        image) class=os-pkgs ;;
    esac
    printf '%s: ' "target/$report.json"
    jq -es --arg class "$class" '
        length == 1 and
        (.[0].Results | type == "array" and
            any(.[]; .Class == $class and
                (.Packages | type == "array" and length > 0 and
                    all(.[]; .ID | type == "string" and length > 0))) and
            all(.[]; type == "object" and
                (.Vulnerabilities == null or
                    (.Vulnerabilities | type == "array" and
                        all(.[]; .Severity | IN("UNKNOWN", "LOW", "MEDIUM"))))))
    ' "target/$report.json"
done
