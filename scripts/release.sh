#!/usr/bin/env bash
# Release helper for PillMate (F-Droid reproducible builds).
#
#   scripts/release.sh bump    X.Y.Z   versionCode+1, versionName, empty fastlane changelogs
#   scripts/release.sh check   X.Y.Z   everything F-Droid needs is in place (+ unit tests)
#   scripts/release.sh build   X.Y.Z   signed APK from a CLEAN clone of tag vX.Y.Z
#   scripts/release.sh publish X.Y.Z   GitHub release with the APK, then verify the download
#
# The APK uploaded to GitHub must come from `build`, never from the working tree:
# F-Droid rebuilds the tag and compares byte by byte (an incremental build gave a
# different classes.dex in 2.1.0).
set -euo pipefail

CERT=95b43bbe32204fa1fcbdf39955c98fa0e378519d739061f28600bf1714c567da
MAX_CHANGELOG=500   # F-Droid limit, in bytes
LOCALES=(en-US es-ES)

REPO=$(git rev-parse --show-toplevel)
GRADLE_FILE="$REPO/app/build.gradle.kts"
cmd=${1:-}; V=${2:-}
[[ -n $cmd && $V =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.]+)?$ ]] || { sed -n 4,7p "$0"; exit 2; }
TAG=v$V
APK_NAME=PillMate-$V.apk

die() { echo "✗ $*" >&2; exit 1; }
ok()  { echo "✓ $*"; }
code_in() { grep -oP 'versionCode = \K[0-9]+' <<<"$1"; }
name_in() { grep -oP 'versionName = "\K[^"]+' <<<"$1"; }
prev_tag() { git -C "$REPO" -c versionsort.suffix=- tag --sort=-v:refname | grep -vx "$TAG" | head -1 || true; }
changelog() { echo "$REPO/fastlane/metadata/android/$1/changelogs/$2.txt"; }

bump() {
  local cur new
  cur=$(code_in "$(cat "$GRADLE_FILE")"); new=$((cur + 1))
  sed -i -E "s/versionCode = $cur\b/versionCode = $new/; s/versionName = \"[^\"]+\"/versionName = \"$V\"/" "$GRADLE_FILE"
  ok "versionCode $cur → $new, versionName $V"
  for l in "${LOCALES[@]}"; do
    local f; f=$(changelog "$l" "$new")
    [[ -e $f ]] || : > "$f"
    echo "  write: ${f#"$REPO"/} (max $MAX_CHANGELOG bytes)"
  done
  echo "  write: '## [$V](…/releases/tag/$TAG) — <date>' at the top of CHANGELOG.md and CHANGELOG-ES.md"
  echo "  write: docs/releases/$TAG.md (GitHub release notes)"
  echo "then:   scripts/release.sh check $V"
}

check() {
  local gradle code name prev pcode
  gradle=$(cat "$GRADLE_FILE"); code=$(code_in "$gradle"); name=$(name_in "$gradle")
  [[ $name == "$V" ]] || die "versionName is $name, expected $V"
  prev=$(prev_tag)
  if [[ -n $prev ]]; then
    pcode=$(code_in "$(git -C "$REPO" show "$prev:app/build.gradle.kts")")
    (( code > pcode )) || die "versionCode $code is not greater than $prev ($pcode)"
  fi
  ok "version $V / code $code (previous: ${prev:-none}${pcode:+ / $pcode})"

  for l in "${LOCALES[@]}"; do
    local f size; f=$(changelog "$l" "$code")
    [[ -s $f ]] || die "missing or empty ${f#"$REPO"/}"
    size=$(wc -c <"$f")
    (( size <= MAX_CHANGELOG )) || die "${f#"$REPO"/} is $size bytes (max $MAX_CHANGELOG)"
    grep -qiE 'TODO|FIXME|XXX' "$f" && die "${f#"$REPO"/} has a TODO"
    ok "changelog $l/$code.txt ($size bytes)"
  done
  for f in CHANGELOG.md CHANGELOG-ES.md; do
    grep -qF "## [$V]" "$REPO/$f" || die "$f has no '## [$V]' entry"
  done
  ok "CHANGELOG.md and CHANGELOG-ES.md"
  [[ -s $REPO/docs/releases/$TAG.md ]] || die "missing docs/releases/$TAG.md"
  ok "release notes docs/releases/$TAG.md"

  # These two files are deliberately kept local-only (foojay toolchain resolver).
  local dirty
  dirty=$(git -C "$REPO" status --porcelain | grep -vE ' (settings\.gradle\.kts|gradle/gradle-daemon-jvm\.properties)$' || true)
  [[ -z $dirty ]] || die "uncommitted changes:"$'\n'"$dirty"
  ok "working tree clean"

  (cd "$REPO" && ./gradlew -q :app:testDebugUnitTest) || die "unit tests failed"
  ok "unit tests"
  echo "next:   commit, then  git tag -a $TAG -m \"PillMate $V\"  and  scripts/release.sh build $V"
}

build() {
  git -C "$REPO" rev-parse -q --verify "refs/tags/$TAG" >/dev/null || die "tag $TAG does not exist"
  local sf apk out
  clone=$(mktemp -d /tmp/pillmate-release.XXXX)   # global on purpose: the EXIT trap runs after build() returns
  trap 'rm -rf "${clone:-}"' EXIT
  git clone -q "$REPO" "$clone"
  git -C "$clone" checkout -q "$TAG"
  grep '^sdk.dir' "$REPO/local.properties" >"$clone/local.properties"

  # Links, not copies: the keystore and its passwords never leave the repo folder.
  [[ -f $REPO/keystore.properties ]] || die "no keystore.properties"
  ln -s "$REPO/keystore.properties" "$clone/keystore.properties"
  sf=$(grep -oP '^storeFile=\K.*' "$REPO/keystore.properties" | tr -d '\r')
  [[ $sf == /* ]] || ln -s "$(realpath -m "$REPO/app/$sf")" "$(realpath -m "$clone/app/$sf")"

  # Same JDK as F-Droid's buildserver (Debian trixie default = 21). 17 and 21 give the same APK
  # for 2.1.0; 25 does not (F-Droid MR 59934). Debian/Ubuntu path; change it if yours differs.
  local jdk=/usr/lib/jvm/java-21-openjdk-amd64
  [[ -x $jdk/bin/java ]] || die "JDK 21 not found at $jdk"
  echo "building $TAG in $clone (clean, no caches, JDK 21)…"
  (cd "$clone" && JAVA_HOME=$jdk PATH=$jdk/bin:$PATH ./gradlew -q --no-daemon --no-build-cache --no-configuration-cache :app:assembleRelease)
  apk=$clone/app/build/outputs/apk/release/app-release.apk
  [[ -f $apk ]] || die "no signed APK (is keystore.properties right?)"

  # Capture first: `| head`/`grep -q` close the pipe early and pipefail would count that as failure.
  local badging certs
  badging=$(aapt2 dump badging "$apk"); badging=${badging%%$'\n'*}
  [[ $badging == *"name='com.d4vram.pillmate' versionCode='"*"' versionName='$V'"* ]] || die "wrong package/version: $badging"
  certs=$(apksigner verify --print-certs "$apk")
  [[ $certs == *"SHA-256 digest: $CERT"* ]] || die "APK not signed with the release key"
  ok "com.d4vram.pillmate $V, signed with ${CERT:0:8}…"

  out=$REPO/app/release/$APK_NAME
  mkdir -p "$(dirname "$out")"
  [[ -e $out ]] && ! cmp -s "$apk" "$out" && mv "$out" "$out.$(date +%Y%m%d%H%M%S).old"
  cp "$apk" "$out"
  ok "app/release/$APK_NAME  sha256 $(sha256sum "$out" | cut -c1-16)…"
  echo "next:   git push origin main $TAG   then  scripts/release.sh publish $V"
}

publish() {
  local apk=$REPO/app/release/$APK_NAME notes=$REPO/docs/releases/$TAG.md tmp
  [[ -f $apk ]] || die "no app/release/$APK_NAME (run build first)"
  git -C "$REPO" ls-remote --exit-code --tags origin "$TAG" >/dev/null || die "tag $TAG is not on GitHub (git push origin $TAG)"
  if gh release view "$TAG" >/dev/null 2>&1; then
    gh release upload "$TAG" "$apk" --clobber
  else
    gh release create "$TAG" "$apk" --title "PillMate $V" --notes-file "$notes"
  fi
  tmp=$(mktemp)
  curl -fsSL -o "$tmp" "https://github.com/D4vRAM369/PillMate/releases/download/$TAG/$APK_NAME"
  [[ $(sha256sum <"$tmp") == $(sha256sum <"$apk") ]] || die "downloaded APK differs from app/release/$APK_NAME"
  rm -f "$tmp"
  ok "GitHub release $TAG serves the clean APK. F-Droid picks it up on its own."
}

case $cmd in
  bump|check|build|publish) "$cmd" ;;
  *) sed -n 4,7p "$0"; exit 2 ;;
esac
