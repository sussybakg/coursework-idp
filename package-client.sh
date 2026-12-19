#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
exec mvn -B -pl client -am -Ppackage-client "-Djpackage.type=${1:-app-image}" clean verify
