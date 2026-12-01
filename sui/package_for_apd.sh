#!/usr/bin/env bash
# Map the vendored Sui release zip into the assets apd embeds.
set -euo pipefail

build_type=${1:?build type (release or debug)}
assets=${2:?assets directory}

root=$(cd "$(dirname "$0")" && pwd)
zip=""
for candidate in "$root"/out/*-"$build_type".zip; do
    [[ -f $candidate ]] || continue
    if [[ -z $zip || $candidate -nt $zip ]]; then
        zip=$candidate
    fi
done
[[ -n $zip ]] || { echo "no Sui payload zip for $build_type" >&2; exit 1; }

version=$(sed -n 's/^version=//p' "$root/payload-version.txt")
version_code=$(sed -n 's/^version_code=//p' "$root/payload-version.txt")
[[ -n $version && -n $version_code ]] || {
    echo "sui/payload-version.txt has no version or version_code" >&2
    exit 1
}

rm -rf "$assets/sui"
exec python3 "$root/package.py" --zip "$zip" --target aarch64 --assets "$assets" \
    --version "$version" --version-code "$version_code" --force
