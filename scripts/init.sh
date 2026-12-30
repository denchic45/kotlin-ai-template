#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

DEFAULT_PACKAGE="com.denchic45.template"
DEFAULT_NAME="Template"

usage() {
    cat <<'EOF'
Usage:
  ./scripts/init.sh <stack> <target-dir> [--package <base.package>] [--name <AppName>] [--force]

Stacks:
  kmp-app           Kotlin Multiplatform Compose app (Android + Desktop + iOS)
  android-only      Android-only Jetpack Compose app
  backend-ktor      Ktor backend (includes common + backend-core)
  backend-jooby     Jooby backend (includes common + backend-core)
  fullstack-ktor    Full-stack (common + backend-core + backend-ktor + kmp-app)
  fullstack-jooby   Full-stack (common + backend-core + backend-jooby + kmp-app)

Options:
  --package <pkg>   Base Kotlin package (default: com.example.<project>)
  --name <name>     Project / app display name (default: target directory basename)
  --force           Allow writing into a non-empty target directory
  -h, --help        Show this help message
EOF
}

if [[ $# -eq 0 ]]; then
    usage
    exit 1
fi

STACK=""
TARGET_DIR=""
BASE_PACKAGE=""
APP_NAME=""
FORCE=0

while [[ $# -gt 0 ]]; do
    case "$1" in
        -h|--help)
            usage
            exit 0
            ;;
        --package)
            BASE_PACKAGE="${2:-}"
            shift 2
            ;;
        --name)
            APP_NAME="${2:-}"
            shift 2
            ;;
        --force)
            FORCE=1
            shift
            ;;
        -*)
            echo "Error: unknown option '$1'" >&2
            usage
            exit 1
            ;;
        *)
            if [[ -z "$STACK" ]]; then
                STACK="$1"
            elif [[ -z "$TARGET_DIR" ]]; then
                TARGET_DIR="$1"
            else
                echo "Error: unexpected argument '$1'" >&2
                usage
                exit 1
            fi
            shift
            ;;
    esac
done

case "$STACK" in
    kmp-app|android-only|backend-ktor|backend-jooby|fullstack-ktor|fullstack-jooby) ;;
    *)
        echo "Error: unsupported stack '$STACK'" >&2
        usage
        exit 1
        ;;
esac

if [[ -z "$TARGET_DIR" ]]; then
    echo "Error: <target-dir> is required" >&2
    usage
    exit 1
fi

mkdir -p "$TARGET_DIR"
TARGET_DIR="$(cd "$TARGET_DIR" && pwd)"

if [[ "$FORCE" -eq 0 ]] && [[ -n "$(ls -A "$TARGET_DIR")" ]]; then
    echo "Error: target directory '$TARGET_DIR' is not empty (use --force to override)" >&2
    exit 1
fi

PROJECT_SLUG="$(basename "$TARGET_DIR" | tr '[:upper:]' '[:lower:]' | sed 's/[^a-z0-9-]/-/g')"
SAFE_PKG_SEGMENT="$(echo "$PROJECT_SLUG" | tr -d '-')"
if [[ -z "$SAFE_PKG_SEGMENT" ]]; then SAFE_PKG_SEGMENT="app"; fi
if [[ -z "$BASE_PACKAGE" ]]; then BASE_PACKAGE="com.example.$SAFE_PKG_SEGMENT"; fi
if [[ -z "$APP_NAME" ]]; then APP_NAME="$(basename "$TARGET_DIR")"; fi

if ! [[ "$BASE_PACKAGE" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]; then
    echo "Error: invalid package name '$BASE_PACKAGE' (expected e.g. com.example.myapp)" >&2
    exit 1
fi

copy_clean() {
    local src="$1"
    local dst="$2"
    mkdir -p "$dst"
    tar -C "$src" \
        --exclude='build' \
        --exclude='.gradle' \
        --exclude='.kotlin' \
        --exclude='local.properties' \
        --exclude='schemas' \
        --exclude='.idea' \
        -cf - . | tar -C "$dst" -xf -
}

rewrite_settings_single() {
    local file="$1"
    python3 - "$file" "$PROJECT_SLUG" <<'EOF'
import pathlib, re, sys
p = pathlib.Path(sys.argv[1])
slug = sys.argv[2]
text = p.read_text(encoding="utf-8")
text = text.replace('includeBuild("../build-logic")', 'includeBuild("build-logic")')
# Gradle automatically loads root gradle/libs.versions.toml as `libs`; declaring it again fails.
text = re.sub(
    r'\n\s*versionCatalogs\s*\{\s*create\("libs"\)\s*\{\s*from\(files\("../../gradle/libs\.versions\.toml"\)\)\s*\}\s*\}',
    '',
    text,
)
text = re.sub(r'rootProject\.name\s*=\s*"[^"]+"', f'rootProject.name = "{slug}"', text, count=1)
p.write_text(text, encoding="utf-8")
EOF
}

rewrite_settings_nested() {
    local file="$1"
    python3 - "$file" <<'EOF'
import pathlib, sys
p = pathlib.Path(sys.argv[1])
text = p.read_text(encoding="utf-8")
text = text.replace('files("../../gradle/libs.versions.toml")', 'files("../gradle/libs.versions.toml")')
p.write_text(text, encoding="utf-8")
EOF
}

echo "==> Scaffolding '$STACK' into $TARGET_DIR"
echo "    package: $BASE_PACKAGE | name: $APP_NAME"

# Shared build-logic & unified version catalog
copy_clean "$REPO_ROOT/templates/build-logic" "$TARGET_DIR/build-logic"
mkdir -p "$TARGET_DIR/gradle"
cp "$REPO_ROOT/gradle/libs.versions.toml" "$TARGET_DIR/gradle/libs.versions.toml"

# Copy stack skeletons
case "$STACK" in
    kmp-app)
        copy_clean "$REPO_ROOT/templates/kmp-app" "$TARGET_DIR"
        rewrite_settings_single "$TARGET_DIR/settings.gradle.kts"
        ;;
    android-only)
        copy_clean "$REPO_ROOT/templates/android-only" "$TARGET_DIR"
        rewrite_settings_single "$TARGET_DIR/settings.gradle.kts"
        ;;
    backend-ktor)
        copy_clean "$REPO_ROOT/templates/common" "$TARGET_DIR/common"
        copy_clean "$REPO_ROOT/templates/backend-core" "$TARGET_DIR/backend-core"
        copy_clean "$REPO_ROOT/templates/backend-ktor" "$TARGET_DIR/backend-ktor"
        rewrite_settings_nested "$TARGET_DIR/common/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-core/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-ktor/settings.gradle.kts"
        ;;
    backend-jooby)
        copy_clean "$REPO_ROOT/templates/common" "$TARGET_DIR/common"
        copy_clean "$REPO_ROOT/templates/backend-core" "$TARGET_DIR/backend-core"
        copy_clean "$REPO_ROOT/templates/backend-jooby" "$TARGET_DIR/backend-jooby"
        rewrite_settings_nested "$TARGET_DIR/common/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-core/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-jooby/settings.gradle.kts"
        ;;
    fullstack-ktor)
        copy_clean "$REPO_ROOT/templates/common" "$TARGET_DIR/common"
        copy_clean "$REPO_ROOT/templates/backend-core" "$TARGET_DIR/backend-core"
        copy_clean "$REPO_ROOT/templates/backend-ktor" "$TARGET_DIR/backend-ktor"
        copy_clean "$REPO_ROOT/templates/kmp-app" "$TARGET_DIR/kmp-app"
        rewrite_settings_nested "$TARGET_DIR/common/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-core/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-ktor/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/kmp-app/settings.gradle.kts"
        ;;
    fullstack-jooby)
        copy_clean "$REPO_ROOT/templates/common" "$TARGET_DIR/common"
        copy_clean "$REPO_ROOT/templates/backend-core" "$TARGET_DIR/backend-core"
        copy_clean "$REPO_ROOT/templates/backend-jooby" "$TARGET_DIR/backend-jooby"
        copy_clean "$REPO_ROOT/templates/kmp-app" "$TARGET_DIR/kmp-app"
        rewrite_settings_nested "$TARGET_DIR/common/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-core/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/backend-jooby/settings.gradle.kts"
        rewrite_settings_nested "$TARGET_DIR/kmp-app/settings.gradle.kts"
        ;;
esac

# Scaffold local PostgreSQL docker-compose.yml, .env.example, and .gitignore for backend/fullstack stacks
case "$STACK" in
    backend-ktor|backend-jooby|fullstack-ktor|fullstack-jooby)
        DB_SLUG=$(python3 -c 'import re, sys; s = re.sub(r"[^a-z0-9]+", "_", sys.argv[1].lower()).strip("_"); print(s or "app")' "$APP_NAME")
        cp "$REPO_ROOT/templates/backend-core/docker-compose.yml" "$TARGET_DIR/docker-compose.yml"
        cp "$REPO_ROOT/templates/backend-core/.env.example" "$TARGET_DIR/.env.example"
        python3 - "$TARGET_DIR/docker-compose.yml" "$TARGET_DIR/.env.example" "$DB_SLUG" <<'EOF'
import pathlib, sys
db_slug = sys.argv[3]
for path_str in sys.argv[1:3]:
    p = pathlib.Path(path_str)
    content = p.read_text(encoding="utf-8")
    p.write_text(content.replace("app_db", f"{db_slug}_db"), encoding="utf-8")
EOF
        if [ ! -f "$TARGET_DIR/.gitignore" ]; then
            cat > "$TARGET_DIR/.gitignore" <<'EOF'
.env
.env.*
!.env.example
.gradle/
build/
.idea/
local.properties
EOF
        elif ! grep -qxF ".env" "$TARGET_DIR/.gitignore"; then
            printf "\n.env\n.env.*\n!.env.example\n" >> "$TARGET_DIR/.gitignore"
        fi
        case "$STACK" in
            backend-ktor|fullstack-ktor) BACKEND_DIR="backend-ktor" ;;
            backend-jooby|fullstack-jooby) BACKEND_DIR="backend-jooby" ;;
        esac
        mkdir -p "$TARGET_DIR/.github/workflows"
        python3 - "$REPO_ROOT/templates/backend-core/.github/workflows/ci.yml" "$TARGET_DIR/.github/workflows/ci.yml" "$BACKEND_DIR" <<'EOF'
import pathlib, sys
src, dst, backend_dir = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
dst.write_text(src.read_text(encoding="utf-8").replace("__BACKEND_DIR__", backend_dir), encoding="utf-8")
EOF
        ;;
esac

# Rename package identifiers in text files & relocate source directories
python3 - "$TARGET_DIR" "$DEFAULT_PACKAGE" "$BASE_PACKAGE" "$DEFAULT_NAME" "$APP_NAME" <<'EOF'
import pathlib, shutil, sys

root = pathlib.Path(sys.argv[1])
old_pkg, new_pkg = sys.argv[2], sys.argv[3]
old_name, new_name = sys.argv[4], sys.argv[5]
old_path = pathlib.Path(*old_pkg.split("."))
new_path = pathlib.Path(*new_pkg.split("."))

text_exts = {".kt", ".kts", ".xml", ".conf", ".yaml", ".yml", ".swift", ".plist", ".properties"}

for file_path in root.rglob("*"):
    if not file_path.is_file():
        continue
    # Do not rewrite build-logic plugin internals
    rel = file_path.relative_to(root)
    if rel.parts[0] == "build-logic":
        continue
    if file_path.suffix not in text_exts:
        continue
    try:
        content = file_path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        continue
    updated = content.replace(old_pkg, new_pkg)
    if file_path.name == "strings.xml":
        updated = updated.replace(f">{old_name}<", f">{new_name}<")
    elif file_path.name == "main.kt":
        updated = updated.replace(f'title = "{old_name}"', f'title = "{new_name}"')
    if updated != content:
        file_path.write_text(updated, encoding="utf-8")

# Move package directories inside kotlin/ source sets (skip build-logic)
if old_pkg != new_pkg:
    candidates = []
    for d in root.rglob(str(old_path)):
        if not d.is_dir():
            continue
        rel = d.relative_to(root)
        if rel.parts[0] == "build-logic":
            continue
        if "kotlin" in rel.parts:
            candidates.append(d)
    for src in sorted(candidates, key=lambda p: len(p.parts), reverse=True):
        # Compute source root right before old_path
        src_root = src
        for _ in old_path.parts:
            src_root = src_root.parent
        dst = src_root / new_path
        dst.mkdir(parents=True, exist_ok=True)
        for item in list(src.iterdir()):
            target = dst / item.name
            if target.exists():
                if target.is_dir():
                    shutil.copytree(item, target, dirs_exist_ok=True)
                    shutil.rmtree(item)
                else:
                    shutil.move(str(item), str(target))
            else:
                shutil.move(str(item), str(target))
        # Prune empty old directories
        cur = src
        while cur != src_root:
            try:
                cur.rmdir()
            except OSError:
                break
            cur = cur.parent
EOF

# Copy only relevant .ai/ rules, stacks, and recipes
mkdir -p "$TARGET_DIR/.ai/rules" "$TARGET_DIR/.ai/stacks" "$TARGET_DIR/.ai/recipes/universal"
cp "$REPO_ROOT"/.ai/rules/*.md "$TARGET_DIR/.ai/rules/"
cp "$REPO_ROOT/.ai/recipes/universal/error-handling.md" "$TARGET_DIR/.ai/recipes/universal/"

STACK_LINKS=""
RECIPE_LINKS="| End-to-end error handling | [.ai/recipes/universal/error-handling.md](.ai/recipes/universal/error-handling.md) |\n"
VERIFY_CMDS=""

case "$STACK" in
    kmp-app)
        cp "$REPO_ROOT/.ai/stacks/kmp.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/client"
        cp "$REPO_ROOT"/.ai/recipes/client/*.md "$TARGET_DIR/.ai/recipes/client/"
        STACK_LINKS="| KMP (Android + Desktop + iOS) | [.ai/stacks/kmp.md](.ai/stacks/kmp.md) |"
        RECIPE_LINKS+="| Client data & auth recipes | \`.ai/recipes/client/\` |"
        VERIFY_CMDS="./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain :desktopApp:compileKotlin :androidApp:compileDebugKotlin"
        ;;
    android-only)
        cp "$REPO_ROOT/.ai/stacks/android-only.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/client"
        cp "$REPO_ROOT"/.ai/recipes/client/*.md "$TARGET_DIR/.ai/recipes/client/"
        STACK_LINKS="| Android-only Compose | [.ai/stacks/android-only.md](.ai/stacks/android-only.md) |"
        RECIPE_LINKS+="| Client data & auth recipes | \`.ai/recipes/client/\` |"
        VERIFY_CMDS="./gradlew :app:compileDebugKotlin"
        ;;
    backend-ktor)
        cp "$REPO_ROOT/.ai/stacks/backend-core.md" "$REPO_ROOT/.ai/stacks/backend-ktor.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/backend"
        cp "$REPO_ROOT"/.ai/recipes/backend/*.md "$TARGET_DIR/.ai/recipes/backend/"
        STACK_LINKS="| Backend Core | [.ai/stacks/backend-core.md](.ai/stacks/backend-core.md) |\n| Backend Ktor | [.ai/stacks/backend-ktor.md](.ai/stacks/backend-ktor.md) |"
        RECIPE_LINKS+="| Backend recipes (CRUD/Service, JWT, OpenAPI, DB migrations, pagination, validation, files, deployment) | \`.ai/recipes/backend/\` |"
        VERIFY_CMDS="cd backend-ktor && ./gradlew check"
        ;;
    backend-jooby)
        cp "$REPO_ROOT/.ai/stacks/backend-core.md" "$REPO_ROOT/.ai/stacks/backend-jooby.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/backend"
        cp "$REPO_ROOT/.ai/recipes/backend/crud-simple-vs-service.md" "$REPO_ROOT/.ai/recipes/backend/auth-jwt.md" "$REPO_ROOT/.ai/recipes/backend/jooby-openapi.md" "$REPO_ROOT/.ai/recipes/backend/db-migrations.md" "$REPO_ROOT/.ai/recipes/backend/pagination.md" "$REPO_ROOT/.ai/recipes/backend/validation.md" "$REPO_ROOT/.ai/recipes/backend/file-storage.md" "$REPO_ROOT/.ai/recipes/backend/deployment.md" "$TARGET_DIR/.ai/recipes/backend/"
        STACK_LINKS="| Backend Core | [.ai/stacks/backend-core.md](.ai/stacks/backend-core.md) |\n| Backend Jooby | [.ai/stacks/backend-jooby.md](.ai/stacks/backend-jooby.md) |"
        RECIPE_LINKS+="| Backend recipes (CRUD/Service, JWT, OpenAPI, DB migrations, pagination, validation, files, deployment) | \`.ai/recipes/backend/\` |"
        VERIFY_CMDS="cd backend-jooby && ./gradlew check"
        ;;
    fullstack-ktor)
        cp "$REPO_ROOT/.ai/stacks/kmp.md" "$REPO_ROOT/.ai/stacks/backend-core.md" "$REPO_ROOT/.ai/stacks/backend-ktor.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/client" "$TARGET_DIR/.ai/recipes/backend"
        cp "$REPO_ROOT"/.ai/recipes/client/*.md "$TARGET_DIR/.ai/recipes/client/"
        cp "$REPO_ROOT"/.ai/recipes/backend/*.md "$TARGET_DIR/.ai/recipes/backend/"
        STACK_LINKS="| KMP (Android + Desktop + iOS) | [.ai/stacks/kmp.md](.ai/stacks/kmp.md) |\n| Backend Core | [.ai/stacks/backend-core.md](.ai/stacks/backend-core.md) |\n| Backend Ktor | [.ai/stacks/backend-ktor.md](.ai/stacks/backend-ktor.md) |"
        RECIPE_LINKS+="| Client recipes | \`.ai/recipes/client/\` |\n| Backend recipes | \`.ai/recipes/backend/\` |"
        VERIFY_CMDS="cd backend-ktor && ./gradlew check && cd ../kmp-app && ./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain :desktopApp:compileKotlin"
        ;;
    fullstack-jooby)
        cp "$REPO_ROOT/.ai/stacks/kmp.md" "$REPO_ROOT/.ai/stacks/backend-core.md" "$REPO_ROOT/.ai/stacks/backend-jooby.md" "$TARGET_DIR/.ai/stacks/"
        mkdir -p "$TARGET_DIR/.ai/recipes/client" "$TARGET_DIR/.ai/recipes/backend"
        cp "$REPO_ROOT"/.ai/recipes/client/*.md "$TARGET_DIR/.ai/recipes/client/"
        cp "$REPO_ROOT/.ai/recipes/backend/crud-simple-vs-service.md" "$REPO_ROOT/.ai/recipes/backend/auth-jwt.md" "$REPO_ROOT/.ai/recipes/backend/jooby-openapi.md" "$REPO_ROOT/.ai/recipes/backend/db-migrations.md" "$REPO_ROOT/.ai/recipes/backend/pagination.md" "$REPO_ROOT/.ai/recipes/backend/validation.md" "$REPO_ROOT/.ai/recipes/backend/file-storage.md" "$REPO_ROOT/.ai/recipes/backend/deployment.md" "$TARGET_DIR/.ai/recipes/backend/"
        STACK_LINKS="| KMP (Android + Desktop + iOS) | [.ai/stacks/kmp.md](.ai/stacks/kmp.md) |\n| Backend Core | [.ai/stacks/backend-core.md](.ai/stacks/backend-core.md) |\n| Backend Jooby | [.ai/stacks/backend-jooby.md](.ai/stacks/backend-jooby.md) |"
        RECIPE_LINKS+="| Client recipes | \`.ai/recipes/client/\` |\n| Backend recipes | \`.ai/recipes/backend/\` |"
        VERIFY_CMDS="cd backend-jooby && ./gradlew check && cd ../kmp-app && ./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain :desktopApp:compileKotlin"
        ;;
esac

# Generate starter AGENTS.md
cat > "$TARGET_DIR/AGENTS.md" <<EOF
# $APP_NAME — Agent Guide

Generated from \`kotlin-ai-template\` (stack: \`$STACK\`, base package: \`$BASE_PACKAGE\`).

## Universal Rules
| When | Read |
| :--- | :--- |
| Kotlin style, Arrow errors, naming | [.ai/rules/kotlin-style.md](.ai/rules/kotlin-style.md) |
| Modules, packages, DTOs, mappers | [.ai/rules/package-structure.md](.ai/rules/package-structure.md) |
| Gradle, version catalog, convention plugins | [.ai/rules/gradle-conventions.md](.ai/rules/gradle-conventions.md) |
| ViewModels, delegates, validation | [.ai/rules/viewmodel.md](.ai/rules/viewmodel.md) |
| Logging | [.ai/rules/logging.md](.ai/rules/logging.md) |
| Testing | [.ai/rules/testing.md](.ai/rules/testing.md) |

## Stack Guides
| Stack | Read |
| :--- | :--- |
$(printf "%b" "$STACK_LINKS")

## Recipes
| Topic | Read |
| :--- | :--- |
$(printf "%b" "$RECIPE_LINKS")

## Verification
\`\`\`bash
$VERIFY_CMDS
\`\`\`
EOF

# Generate tailored .gitignore for the new project
cat > "$TARGET_DIR/.gitignore" <<'EOF'
### Gradle & Kotlin ###
.gradle/
.kotlin/
build/
!**/src/main/**/build/
!**/src/test/**/build/
local.properties

### JVM Crash & Heap Dumps ###
*.hprof
hs_err_pid*
replay_pid*

### Secrets & Signing ###
.env
.env.*
!.env.example
*.jks
*.keystore
keystore.properties

### IDEs ###
.idea/
*.iml
*.iws
*.ipr
.run/
.vscode/

### OS & Temp ###
.DS_Store
Thumbs.db
Desktop.ini
*.tmp
*.log
EOF

case "$STACK" in
    kmp-app|fullstack-ktor|fullstack-jooby)
        cat >> "$TARGET_DIR/.gitignore" <<'EOF'

### Android ###
captures/
.cxx/
.externalNativeBuild/
*.apk
*.aab
*.ap_
*.dex

### iOS / Xcode ###
DerivedData/
xcuserdata/
*.xcodeproj/xcuserdata/
*.xcworkspace/xcuserdata/
*.ipa
*.dSYM
*.dSYM.zip
*.hmap
Pods/
EOF
        ;;
    android-only)
        cat >> "$TARGET_DIR/.gitignore" <<'EOF'

### Android ###
captures/
.cxx/
.externalNativeBuild/
*.apk
*.aab
*.ap_
*.dex
EOF
        ;;
esac

case "$STACK" in
    backend-ktor|backend-jooby|fullstack-ktor|fullstack-jooby)
        cat >> "$TARGET_DIR/.gitignore" <<'EOF'

### Backend Runtime ###
/logs/
/data/
/tmp/
/backend/logs/
/backend/data/
/backend/tmp/
EOF
        ;;
esac

echo "==> Done!"
echo "Next steps:"
echo "  cd $TARGET_DIR"
echo "  $VERIFY_CMDS"
