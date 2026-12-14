#!/usr/bin/env bash
# 本地打一个带版本号的 Android Debug APK。
#
# 默认基于 origin/main，另开一个新的 worktree，只在那个目录里改版本号。
# 不改主工作树，不 commit，不写回仓库，不安装，不部署。
#
# 版本号：看「安装包」目录和 --out 目录里已有的 Qlutch-x.y.z-code-sha.apk，
# 以及已有打包 worktree 里的 gradle 版本，取最大的再把 patch 加 1。
# versionCode = major*10000 + minor*100 + patch，且至少比已有最大 code 大 1。
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DEFAULT_OUT="/Users/zenghui/Documents/code/qlutch/v1.0.0/安装包"
OUT="$DEFAULT_OUT"
REF="origin/main"
DRY=0

info() { printf '\033[36m==>\033[0m %s\n' "$*"; }
warn() { printf '\033[33m!!\033[0m %s\n' "$*" >&2; }
die()  { printf '\033[31mERR\033[0m %s\n' "$*" >&2; exit 1; }

usage() {
  cat <<USAGE
用法: tools/android/build-apk.sh [选项]

  --out DIR         APK 输出目录（默认 ${DEFAULT_OUT}）
  --ref REF         打包基于的提交（默认 origin/main）
  --dry-run         只打印将使用的版本、提交和输出路径，不构建
  -h, --help        显示本帮助

例子:
  tools/android/build-apk.sh
  tools/android/build-apk.sh --out ~/Desktop
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --out) OUT="$2"; shift 2 ;;
    --ref) REF="$2"; shift 2 ;;
    --dry-run) DRY=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1（--help 看用法）" ;;
  esac
done

case "$OUT" in
  "~"|"~/"*) OUT="${HOME}${OUT#\~}" ;;
esac

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
[ -d "$SDK" ] || die "找不到 Android SDK：${SDK}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  :
elif [ -x "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/java" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
else
  JH="$(/usr/libexec/java_home -v 17 2>/dev/null || /usr/libexec/java_home 2>/dev/null || true)"
  [ -n "$JH" ] && export JAVA_HOME="$JH"
fi
[ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ] || die "找不到 JDK"

cd "$REPO_ROOT"
BASE_SHA="$(git rev-parse "${REF}^{commit}")"
SHORT="$(printf '%s' "$BASE_SHA" | cut -c1-8)"

# Collect known shipped versions: apk filenames and build-worktree gradle files.
collect_versions() {
  local dir name
  for dir in "$DEFAULT_OUT" "$OUT" "$HOME/Desktop"; do
    [ -d "$dir" ] || continue
    for name in "$dir"/Qlutch-*.apk; do
      [ -e "$name" ] || continue
      basename "$name"
    done
  done
  for dir in "$REPO_ROOT"/qlutch-build-*; do
    [ -f "$dir/apps/android/app/build.gradle.kts" ] || continue
    grep -E 'versionName = "' "$dir/apps/android/app/build.gradle.kts" | head -1
    grep -E 'versionCode = ' "$dir/apps/android/app/build.gradle.kts" | head -1
  done
}

NEXT="$(collect_versions | python3 -c '
import re, sys
best_name = (0, 1, 0)
best_code = 100
text = sys.stdin.read()
for m in re.finditer(r"Qlutch-(\d+)\.(\d+)\.(\d+)-(\d+)-", text):
    trip = tuple(int(x) for x in m.group(1, 2, 3))
    code = int(m.group(4))
    if trip > best_name:
        best_name = trip
    if code > best_code:
        best_code = code
for m in re.finditer(r"versionName = \"(\d+)\.(\d+)\.(\d+)\"", text):
    trip = tuple(int(x) for x in m.group(1, 2, 3))
    if trip > best_name:
        best_name = trip
for m in re.finditer(r"versionCode = (\d+)", text):
    code = int(m.group(1))
    if code > best_code:
        best_code = code
major, minor, patch = best_name
patch += 1
name = f"{major}.{minor}.{patch}"
formula = major * 10000 + minor * 100 + patch
code = max(formula, best_code + 1)
print(name, code)
')"

AUTO_NAME="$(printf '%s' "$NEXT" | awk '{print $1}')"
AUTO_CODE="$(printf '%s' "$NEXT" | awk '{print $2}')"

VERSION="$AUTO_NAME"
VERSION_CODE="$AUTO_CODE"

STAMP="$(date +%Y%m%d-%H%M%S)"
WT="$REPO_ROOT/qlutch-build-${SHORT}-${VERSION}-${STAMP}"
APK_NAME="Qlutch-${VERSION}-${VERSION_CODE}-${SHORT}.apk"
DEST="$OUT/$APK_NAME"

info "基于 ${REF} = ${BASE_SHA}"
info "版本 ${VERSION} (${VERSION_CODE})"
info "输出 ${DEST}"
info "打包目录 ${WT}"

if [ "$DRY" = "1" ]; then
  info "dry-run：没有创建 worktree，没有构建"
  exit 0
fi

[ -e "$WT" ] && die "打包目录已存在：${WT}"
[ -e "$DEST" ] && die "输出文件已存在，拒绝覆盖：${DEST}"

git worktree add --detach "$WT" "$BASE_SHA"

GRADLE="$WT/apps/android/app/build.gradle.kts"
python3 - "$GRADLE" "$VERSION" "$VERSION_CODE" << 'PY'
import re, sys
path, version, code = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path).read()
text2, n1 = re.subn(r'versionCode = \d+', f'versionCode = {code}', text, count=1)
text3, n2 = re.subn(r'versionName = "[^"]+"', f'versionName = "{version}"', text2, count=1)
if n1 != 1 or n2 != 1:
    raise SystemExit(f"version fields not updated: code={n1} name={n2}")
open(path, "w").write(text3)
PY

if [ ! -f "$WT/apps/android/local.properties" ] && [ -f "$REPO_ROOT/apps/android/local.properties" ]; then
  cp "$REPO_ROOT/apps/android/local.properties" "$WT/apps/android/local.properties"
fi

cd "$WT/apps/android"
[ -x ./gradlew ] || chmod +x ./gradlew
./gradlew --console=plain :app:assembleDebug

BUILT="$WT/apps/android/app/build/outputs/apk/debug/app-debug.apk"
[ -f "$BUILT" ] || die "没有产出 APK：$BUILT"

AAPT="$(ls "$SDK"/build-tools/*/aapt 2>/dev/null | sort | tail -1 || true)"
[ -n "$AAPT" ] || die "找不到 aapt"
BADGING="$("$AAPT" dump badging "$BUILT" | head -1)"
printf '%s\n' "$BADGING"
printf '%s' "$BADGING" | grep -q "versionName='${VERSION}'" || die "APK 的 versionName 不是 ${VERSION}"
printf '%s' "$BADGING" | grep -q "versionCode='${VERSION_CODE}'" || die "APK 的 versionCode 不是 ${VERSION_CODE}"

mkdir -p "$OUT"
cp -p "$BUILT" "$DEST"
info "已写出 ${DEST}"
shasum -a 256 "$DEST"
info "版本号只改在 ${WT}，没有写回仓库，没有安装，没有部署。"
