#!/usr/bin/env bash
# 모듈별 배포 계획을 계산한다.
#
# 사용법: release-plan.sh [bump] [modules]
#   bump    : auto(기본) | patch | minor | major
#   modules : 강제로 대상을 좁힐 모듈 이름 (쉼표 구분, 비우면 전체)
#
# 모듈별 규칙
#   - 대상: settings.gradle 의 include 모듈 (루트 프로젝트는 배포하지 않는다)
#   - 태그: <모듈명>-v1.2.3
#   - 현재 버전: 마지막 태그와 GitHub Packages 에 배포된 최신 버전 중 큰 값
#   - 마지막 태그 이후, 해당 모듈 디렉토리를 건드린 커밋만 본다
#   - 공통 빌드 파일(build.gradle, settings.gradle 등) 변경으로는 배포하지 않는다. 필요하면 수동 실행으로 대상 모듈을 지정한다
#   - 커밋 메시지(Conventional Commits)로 버전 결정
#       feat!: / fix!: ... 또는 본문 "BREAKING CHANGE" → major
#       feat:                                          → minor
#       fix: / perf:                                   → patch
#       그 외 (docs, chore, refactor, test, ci ...)     → 배포 안 함
#
# 결과 (현재 디렉토리에 생성)
#   release-plan.txt  : 배포할 모듈 한 줄씩 "이름|새버전|새태그|이전태그"
#   version-args.txt  : 모든 모듈의 버전 지정 인자 (-Pversion.<모듈>=x.y.z)
set -euo pipefail

BUMP_INPUT="${1:-auto}"
FORCE_MODULES="${2:-}"

GROUP=$(sed -nE 's/^group=([^[:space:]]+).*/\1/p' gradle.properties)
OWNER=$(sed -nE 's/^gpr\.repo=([^/]+)\/.*/\1/p' gradle.properties)
mapfile -t MODULES < <(grep -E '^[[:space:]]*include' settings.gradle | grep -oE "['\"][^'\"]+['\"]" | tr -d "'\":")

in_force_list() {
  [ -z "$FORCE_MODULES" ] && return 0
  local m
  IFS=',' read -ra list <<< "$FORCE_MODULES"
  for m in "${list[@]}"; do [ "$(echo "$m" | xargs)" = "$1" ] && return 0; done
  return 1
}

latest_published() {
  gh api "orgs/${OWNER}/packages/maven/${GROUP}.$1/versions" --paginate --jq '.[].name' 2>/dev/null \
    | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sort -V | tail -n1 || true
}

max_version() { printf '%s\n' "$1" "$2" | sort -V | tail -n1; }

: > release-plan.txt
version_args=()
planned=0

for module in "${MODULES[@]}"; do
  prefix="${module}-v"
  latest=$(git tag --list "${prefix}[0-9]*.[0-9]*.[0-9]*" --sort=-v:refname | head -n1)
  tagged="${latest#"$prefix"}"
  tagged="${tagged:-0.0.0}"
  published=$(latest_published "$module")
  published="${published:-0.0.0}"
  current=$(max_version "$tagged" "$published")
  if [ "$current" != "$tagged" ]; then
    echo "  ⚠ ${module}: 태그(${tagged})보다 배포된 버전(${published})이 높습니다. ${published} 기준으로 계산합니다."
  fi
  if [ -n "$latest" ]; then range="${latest}..HEAD"; else range="HEAD"; fi

  bump=none
  if in_force_list "$module"; then
    if [ "$BUMP_INPUT" != "auto" ]; then
      bump="$BUMP_INPUT"
    else
      subjects=$(git log "$range" --format='%s' -- "$module")
      bodies=$(git log "$range" --format='%b' -- "$module")
      type='[a-zA-Z]+(\([^)]*\))?'
      if echo "$subjects" | grep -Eq "^${type}![[:space:]]*:" || echo "$bodies" | grep -Eq '^BREAKING[ -]CHANGE:'; then
        bump=major
      elif echo "$subjects" | grep -Eq '^feat(\([^)]*\))?[[:space:]]*:'; then
        bump=minor
      elif echo "$subjects" | grep -Eq '^(fix|perf)(\([^)]*\))?[[:space:]]*:'; then
        bump=patch
      fi
    fi
  fi

  next="$current"
  if [ "$bump" != "none" ]; then
    IFS='.' read -r major minor patch <<< "$current"
    case "$bump" in
      major) major=$((major + 1)); minor=0; patch=0 ;;
      minor) minor=$((minor + 1)); patch=0 ;;
      patch) patch=$((patch + 1)) ;;
    esac
    next="${major}.${minor}.${patch}"
    echo "${module}|${next}|${prefix}${next}|${latest}" >> release-plan.txt
    planned=$((planned + 1))
    echo "[배포] ${module}: ${current} → ${prefix}${next} (${bump})"
  else
    echo "[유지] ${module}: ${current} (변경 없음)"
    if [ "$current" = "0.0.0" ]; then
      echo "  ⚠ ${module} 은 아직 한 번도 배포되지 않았습니다. 이 모듈에 의존하는 모듈의 POM 이 0.0.0 을 가리킬 수 있습니다."
    fi
  fi

  # 배포하지 않는 모듈도 현재 버전을 넘겨야 의존하는 모듈의 POM 에 올바른 버전이 기록된다
  version_args+=("-Pversion.${module}=${next}")
done

echo "${version_args[*]}" > version-args.txt

if [ "$planned" -eq 0 ]; then
  echo "배포 대상 모듈이 없습니다."
fi
