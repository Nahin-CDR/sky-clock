#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
version=8.9
if command -v gradle >/dev/null && gradle --version | grep -q "Gradle $version"; then
  gradle wrapper --gradle-version "$version" --distribution-type bin
else
  tmp=$(mktemp -d)
  trap 'rm -rf "$tmp"' EXIT
  base="https://services.gradle.org/distributions/gradle-$version-bin.zip"
  curl --fail --location --retry 2 "$base" -o "$tmp/gradle.zip"
  curl --fail --location --retry 2 "$base.sha256" -o "$tmp/checksum"
  expected=$(tr -d '[:space:]' < "$tmp/checksum")
  actual=$(shasum -a 256 "$tmp/gradle.zip" | awk '{print $1}')
  [[ "$actual" == "$expected" ]] || { echo 'Gradle checksum mismatch' >&2; exit 1; }
  unzip -q "$tmp/gradle.zip" -d "$tmp"
  "$tmp/gradle-$version/bin/gradle" wrapper --gradle-version "$version" --distribution-type bin
fi
