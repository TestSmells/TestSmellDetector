#!/usr/bin/env bash
# Turns a release tag into a version, rejecting anything that is not a strict semantic version.
#
#   release-version.sh v3.0.0        prints: version=3.0.0 and prerelease=false
#   release-version.sh v3.0.0-rc.1   prints: version=3.0.0-rc.1 and prerelease=true
#   release-version.sh --self-test   checks the rules below against valid and invalid tags
#
# The pattern is the one from https://semver.org (section "Is there a suggested regular expression"),
# without build metadata (+...), which Maven versions and tags don't need. It rejects leading zeros
# in numeric identifiers and empty pre-release identifiers.
set -euo pipefail

NUM='(0|[1-9][0-9]*)'
PRE_ID='(0|[1-9][0-9]*|[0-9]*[A-Za-z-][0-9A-Za-z-]*)'
SEMVER="^${NUM}\.${NUM}\.${NUM}(-${PRE_ID}(\.${PRE_ID})*)?\$"

is_valid_tag() {
  local tag="$1"
  [[ "$tag" == v* ]] || return 1
  [[ "${tag#v}" =~ $SEMVER ]]
}

if [ "${1:-}" = "--self-test" ]; then
  failures=0
  for tag in v0.0.0 v3.0.0 v10.20.30 v3.0.0-rc.1 v3.0.0-alpha v3.0.0-alpha.beta.1 v3.0.0-0 v3.0.0-x-y.0a v0.0.0-dryrun; do
    if ! is_valid_tag "$tag"; then echo "FAIL: valid tag rejected: $tag"; failures=$((failures + 1)); fi
  done
  for tag in 3.0.0 v3.0 v3 v3.0.0.1 v01.2.3 v1.02.3 v1.2.03 v1.2.3- v1.2.3-.. v1.2.3-rc..1 v1.2.3-rc. v1.2.3-01 \
             v1.2.3+build v1.2.3-rc_1 vNext v 'v1.2.3 ' '' v1.2.3-rc.1/x; do
    if is_valid_tag "$tag"; then echo "FAIL: invalid tag accepted: '$tag'"; failures=$((failures + 1)); fi
  done
  if [ "$failures" -ne 0 ]; then echo "$failures failure(s)"; exit 1; fi
  echo "All tag checks passed"
  exit 0
fi

tag="${1:?usage: release-version.sh TAG | --self-test}"
if ! is_valid_tag "$tag"; then
  echo "::error::Tag '$tag' is not a semantic version like v3.0.0 or v3.0.0-rc.1" >&2
  exit 1
fi
version="${tag#v}"
case "$version" in *-*) prerelease=true ;; *) prerelease=false ;; esac
echo "version=$version"
echo "prerelease=$prerelease"
