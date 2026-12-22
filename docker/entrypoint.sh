#!/usr/bin/env bash
# 컨테이너 시작 시: 토큰 확인 → GitHub에서 clone → 명령 실행 → 기록을 /out에 보존
set -euo pipefail
: "${CLAUDE_CODE_OAUTH_TOKEN:?CLAUDE_CODE_OAUTH_TOKEN 없음}"
: "${GH_TOKEN:?GH_TOKEN 없음}"
REPO="${REPO:-HyoSeonLee/agent-lab}"

# git이 GH_TOKEN으로 GitHub에 접속하게 함 (토큰은 파일에 저장하지 않음)
git config --global credential.helper '!f() { echo username=x-access-token; echo "password=$GH_TOKEN"; }; f'

git clone --quiet "https://github.com/$REPO.git" "$HOME/agent-lab"
cd "$HOME/agent-lab"

rc=0
"$@" || rc=$?

# 컨테이너는 끝나면 지워지므로(--rm) 로그·호출 기록·브랜치를 밖에 남긴다
if [ -d /out ]; then
  out="/out/$(date +%Y%m%d-%H%M%S)"
  mkdir -p "$out"
  cp -r build/issue "$out/logs" 2>/dev/null || true
  cp -r "$HOME/.claude/projects" "$out/transcripts" 2>/dev/null || true
  git bundle create "$out/repo.bundle" --all 2>/dev/null || true
  echo "[docker] 종료 코드 $rc, 기록: $(basename "$out")"
fi
exit "$rc"
