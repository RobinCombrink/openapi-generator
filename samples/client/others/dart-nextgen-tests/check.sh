#!/usr/bin/env bash
# Usage: check.sh packages | behaviour | browser
set -euo pipefail

cd "$(dirname "$0")"
here=$PWD
others=$(dirname "$here")
petstore=$(cd "$here/../../../openapi3/client/petstore/dart-nextgen" && pwd)

check_package() {
  echo "== $1"
  cd "$1"
  dart pub get
  dart analyze --fatal-infos
  if compgen -G 'test/*_test.dart' > /dev/null; then
    dart test --reporter failures-only
  fi
}

with_client() {
  cd "$here"
  rm -f pubspec_overrides.yaml
  if [[ "$1" == dio ]]; then
    cp clients/dio/pubspec_overrides_for_suite.yaml pubspec_overrides.yaml
  fi
  dart pub get
  shift
  "$@"
  rm -f pubspec_overrides.yaml
}

case "${1:-}" in
  packages)
    for package in "$others"/dart-nextgen/*/ "$others"/dart-nextgen-dio/*/ "$petstore"/*/; do
      check_package "$package"
    done
    ;;
  behaviour)
    for client in http dio; do
      with_client "$client" dart analyze --fatal-infos
      with_client "$client" dart test --reporter failures-only
      check_package "$here/clients/$client"
    done
    ;;
  browser)
    for client in http dio; do
      with_client "$client" dart test --platform vm,chrome --compiler dart2js,dart2wasm --reporter failures-only browser
    done
    ;;
  *)
    grep '^# Usage' "$here/check.sh" | cut -c3-
    exit 2
    ;;
esac
