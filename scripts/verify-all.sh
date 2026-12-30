#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

SKIP_SMOKE=0
SKIP_SAMPLES=0

while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-smoke)
            SKIP_SMOKE=1
            shift
            ;;
        --skip-samples)
            SKIP_SAMPLES=1
            shift
            ;;
        -h|--help)
            echo "Usage: ./scripts/verify-all.sh [--skip-smoke] [--skip-samples]"
            exit 0
            ;;
        *)
            echo "Unknown option: $1" >&2
            exit 1
            ;;
    esac
done

run_step() {
    local label="$1"
    shift
    echo ""
    echo "========================================"
    echo "STEP: $label"
    echo "========================================"
    "$@"
}

run_step "templates/build-logic" bash -c "cd '$REPO_ROOT/templates/build-logic' && ./gradlew check"

run_step "components" bash -c "cd '$REPO_ROOT/components' && ./gradlew projects :common:allTests :client-data:compileKotlinJvm :client-data:compileAndroidMain :compose:compileKotlinJvm :compose:compileAndroidMain :backend-core:test :backend-ktor:test :backend-jooby:test"

run_step "templates/backend-ktor" bash -c "cd '$REPO_ROOT/templates/backend-ktor' && ./gradlew check"

run_step "templates/backend-jooby" bash -c "cd '$REPO_ROOT/templates/backend-jooby' && ./gradlew check"

run_step "templates/kmp-app" bash -c "cd '$REPO_ROOT/templates/kmp-app' && ./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain :desktopApp:compileKotlin :androidApp:compileDebugKotlin"

run_step "templates/android-only" bash -c "cd '$REPO_ROOT/templates/android-only' && ./gradlew :app:compileDebugKotlin"

if [[ "$SKIP_SAMPLES" -eq 0 ]]; then
    run_step "samples/notes-fullstack/backend" bash -c "cd '$REPO_ROOT/samples/notes-fullstack/backend' && ./gradlew check"
    run_step "samples/notes-fullstack/kmp-app" bash -c "cd '$REPO_ROOT/samples/notes-fullstack/kmp-app' && ./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain"
fi

if [[ "$SKIP_SMOKE" -eq 0 ]]; then
    SMOKE_DIR="$(mktemp -d)"
    trap 'rm -rf "$SMOKE_DIR"' EXIT

    run_step "smoke: init.sh kmp-app" bash -c "
        '$REPO_ROOT/scripts/init.sh' kmp-app '$SMOKE_DIR/smoke-kmp' --package com.acme.smokekmp --name SmokeKmp
        if [ -f '$REPO_ROOT/templates/kmp-app/local.properties' ]; then
            cp '$REPO_ROOT/templates/kmp-app/local.properties' '$SMOKE_DIR/smoke-kmp/local.properties'
        fi
        cd '$SMOKE_DIR/smoke-kmp' && ./gradlew :shared:compileKotlinJvm :desktopApp:compileKotlin
    "

    run_step "smoke: init.sh backend-ktor" bash -c "
        '$REPO_ROOT/scripts/init.sh' backend-ktor '$SMOKE_DIR/smoke-ktor' --package com.acme.smokektor --name SmokeKtor
        cd '$SMOKE_DIR/smoke-ktor/backend-ktor' && ./gradlew check
    "
fi

echo ""
echo "========================================"
echo "ALL VERIFICATION STEPS PASSED"
echo "========================================"
