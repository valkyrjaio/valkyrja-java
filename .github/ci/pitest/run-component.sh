#!/usr/bin/env bash
#
# This file is part of the Valkyrja Framework package.
#
# Copyright (c) 2016-present Melech Mizrachi
#
# Released under the MIT License. See LICENSE.md for details.
#
# ---------------------------------------------------------------------------
# Mutation test one component.
#
# The initial test run and the mutants use only the tests of the component, so a component that
# fails or takes too long never affects another one.
#
# Usage:
#     ./run-component.sh <component> [gradle options]
#
# Environment:
#     THREADS  The number of parallel mutants (default: 4).
set -euo pipefail

component="${1:?Name the component to test}"
shift

pitest_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$pitest_dir/../../.." && pwd)"

# The name becomes part of a path that this script deletes
if [[ ! "$component" =~ ^[a-z]+$ ]] \
  || [[ ! -d "$root/src/main/java/io/valkyrja/$component" && ! -d "$root/src/gleipnir/java/io/valkyrja/$component" ]]; then
  echo "$component is not a component of src/main/java/io/valkyrja or src/gleipnir/java/io/valkyrja." >&2
  exit 1
fi

tests="$root/.github/ci/junit/src/test/java/io/valkyrja/tests"

# A component that holds only contracts has no test, and PIT fails on a run without mutants
if [[ ! -d "$tests/unit/$component" && ! -d "$tests/functional/$component" ]]; then
  echo "$component has no tests, so there is nothing to mutate."
  exit 0
fi

reports="$pitest_dir/build/$component"

rm -rf "$reports"
mkdir -p "$reports"

gradle=gradle
if [[ -x "$root/gradlew" ]]; then
  gradle="$root/gradlew"
fi

exec "$gradle" --project-dir="$pitest_dir" pitest \
  -Pcomponent="$component" -Pthreads="${THREADS:-4}" "$@"
