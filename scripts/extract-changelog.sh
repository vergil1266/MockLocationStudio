#!/usr/bin/env bash
# Extracts the changelog section for a release tag (e.g. v1.2.3).
# Usage: bash scripts/extract-changelog.sh v1.2.3 > release-notes.md
set -euo pipefail

tag="${1:-${GITHUB_REF_NAME:-}}"
if [[ -z "${tag}" ]]; then
  echo "usage: $0 <vX.Y.Z>" >&2
  exit 2
fi

version="${tag#v}"
awk -v version="${version}" '
  BEGIN {
    gsub(/\./, "\\.", version)
    found = 0
  }
  $0 ~ "^## \\[v?" version "\\]" { print; found = 1; next }
  found && $0 ~ "^## \\[" { exit }
  found { print }
' CHANGELOG.md
