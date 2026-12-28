#!/usr/bin/env bash
# Print the Maven version used by Android verification tools in sibling projects.
set -eu
properties="$(cd "$(dirname "$0")/.." && pwd)/gradle.properties"
awk -F= '
    /^KUIKLY_VERSION=/ { version = $2; versions++ }
    /^KUIKLY_KOTLIN=/ { suffix = $2; suffixes++ }
    END {
        if (versions != 1 || suffixes != 1 || !version || !suffix) {
            print "Missing or ambiguous Kuikly coordinates" > "/dev/stderr"
            exit 1
        }
        print version "-" suffix
    }
' "$properties"
