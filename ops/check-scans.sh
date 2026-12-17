#!/bin/sh
set -eu
# An absent, empty or unrelated report must not pass the severity gate.
for report in sca image; do
    case "$report" in
        sca) class=lang-pkgs ;;
        image) class=os-pkgs ;;
    esac
    jq -es --arg class "$class" '
        length == 1 and
        (.[0].Results | type == "array" and
            any(.[]; .Class == $class and (.Packages | length > 0)) and
            all(.[].Vulnerabilities[]?; .Severity != "HIGH" and .Severity != "CRITICAL"))
    ' "target/$report.json"
done
