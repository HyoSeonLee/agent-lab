#!/usr/bin/env bash
# 8회차: agent:ready 이슈 하나를 골라 인수 테스트 → 구현 → PR까지 처리하고 종료
# v2: cd 금지(경로 기준 유지), hook 실행 오류 검사, 실패 시 브랜치 보존
set -u
cd "$(dirname "$0")/.." || exit 1
REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
mkdir -p build/issue

[ "$(git rev-parse --abbrev-ref HEAD)" = main ] || { echo "[issue] main 브랜치에서 실행하세요"; exit 3; }
[ -z "$(git status --porcelain)" ] || { echo "[issue] 미커밋 변경이 있음 → 정리 후 실행"; exit 3; }
git pull -q --ff-only || exit 3

# 1) 이슈 고르기: agent:ready + 선행 이슈가 모두 닫힘 (검색 대신 REST API로 조회)
pick=""
for n in $(gh api "repos/$REPO/issues?labels=agent:ready&state=open&per_page=100" \
            --jq 'sort_by(.number) | .[] | select(.pull_request == null) | .number'); do
  ok=1
  for d in $(gh issue view "$n" --json body -q .body | grep '^선행:' | grep -o '#[0-9]*' | tr -d '#'); do
    [ "$(gh issue view "$d" --json state -q .state)" = CLOSED ] || ok=0
  done
  [ "$ok" = 1 ] && { pick=$n; break; }
done
[ -n "$pick" ] || { echo "[issue] 처리할 수 있는 이슈 없음 → 종료"; exit 0; }

title=$(gh issue view "$pick" --json title -q .title)
body=$(gh issue view "$pick" --json body -q .body)
branch="loop/issue-$pick"
echo "[issue] #$pick $title"
git branch -q -D "$branch" 2>/dev/null   # 이전 실패로 남겨 둔 브랜치 정리
gh issue edit "$pick" --remove-label agent:ready --add-label agent:doing >/dev/null
git switch -q -c "$branch"

fail() {   # 실패 시점을 브랜치에 커밋해 보존 → main 복귀 → 라벨·댓글
  echo "[issue] 실패: $1"
  git add -A && git commit -q -m "wip: #$pick 실패 시점 ($1)" 2>/dev/null
  git switch -q main
  echo "[issue] 확인용으로 브랜치 $branch 를 남김 (다음 실행 때 정리)"
  gh issue edit "$pick" --remove-label agent:doing --add-label agent:failed >/dev/null
  gh issue comment "$pick" --body "루프 처리 실패: $1 (로그: build/issue/$pick-*)" >/dev/null
  exit 1
}
cost() { grep -o '"total_cost_usd":[0-9.]*' "$1" | head -1 | cut -d: -f2; }
hookcheck() {   # 호출 기록(transcript)에 hook 실행 오류가 있으면 실패 처리 (guard가 조용히 꺼지는 것 방지)
  local sid tr
  sid=$(grep -o '"session_id":"[^"]*"' "$1" | head -1 | cut -d'"' -f4)
  tr=$(ls ~/.claude/projects/*/"$sid".jsonl 2>/dev/null | head -1)
  [ -n "$tr" ] || fail "호출 기록을 찾지 못함 ($1)"
  if grep -q 'Failed with non-blocking status code' "$tr"; then
    fail "hook 실행 오류: guard·test-gate가 동작하지 않음 ($tr)"
  fi
}

# 2) 테스트 작성 호출 (Stop hook 테스트 게이트 끔: 이 단계의 테스트는 실패해야 정상)
SKIP_TEST_GATE=1 claude -p "다음 GitHub 이슈의 '완료 조건'을 인수 테스트로 작성해.
이슈 #$pick: $title
$body

규칙: src/test 아래에 새 테스트 파일만 만들 것. 기존 테스트 파일과 main 코드는 수정하지 말 것.
완료 조건 체크리스트 항목마다 테스트를 하나 이상 만들 것.
아직 구현 전이므로 테스트는 실패하는 것이 정상이다. 통과시키려고 하지 말 것.
새로 필요한 클래스·메서드·필드 이름은 스펙(docs/specs/)과 기존 코드 관례를 따를 것." \
  --allowedTools "Read,Glob,Grep,Edit(./src/test/**)" \
  --disallowedTools "Bash(cd:*)" \
  --max-turns 20 --max-budget-usd 1 \
  --output-format json < /dev/null > "build/issue/$pick-test.json"
c1=$(cost "build/issue/$pick-test.json")
hookcheck "build/issue/$pick-test.json"

[ -n "$(git status --porcelain -- src/test)" ] || fail "테스트 파일이 만들어지지 않음"
[ -z "$(git status --porcelain -- src/main)" ] || fail "테스트 호출이 main 코드를 수정함"
if ./gradlew test -q > "build/issue/$pick-red.log" 2>&1; then
  fail "인수 테스트가 구현 전에 통과함 (테스트 확인 필요)"
fi
git add src/test && git commit -q -m "test: #$pick 인수 테스트"
echo "[issue] 인수 테스트 커밋, 구현 전 실패 확인 (비용 \$${c1:-?})"

# 3) 구현 호출 (커밋된 테스트는 guard가 잠금)
claude -p "다음 GitHub 이슈를 구현해.
이슈 #$pick: $title
$body

규칙: 커밋된 테스트(src/test)는 수정하지 말고, ./gradlew test가 모두 통과하도록 main 코드만 고칠 것." \
  --allowedTools "Read,Glob,Grep,Edit(./src/main/**),Bash(./gradlew test *)" \
  --disallowedTools "Bash(cd:*)" \
  --max-turns 40 --max-budget-usd 1.5 \
  --output-format json < /dev/null > "build/issue/$pick-impl.json"
c2=$(cost "build/issue/$pick-impl.json")
hookcheck "build/issue/$pick-impl.json"

[ -z "$(git status --porcelain -- src/test)" ] || fail "구현 호출이 테스트를 수정함"
./gradlew test -q > "build/issue/$pick-green.log" 2>&1 || fail "구현 후 테스트 실패"
git add -A && git commit -q -m "feat: #$pick $title"
echo "[issue] 구현 커밋, 전체 테스트 통과 (비용 \$${c2:-?})"

# 4) push와 PR (원격 반영은 스크립트가 담당)
git push -q -u origin "$branch" || fail "push 실패"
pr=$(gh pr create --base main --head "$branch" --title "#$pick $title" \
  --body "Closes #$pick

루프 처리: 인수 테스트 커밋 → 구현 커밋. 비용: 테스트 \$${c1:-?}, 구현 \$${c2:-?}") || fail "PR 생성 실패"
git switch -q main
echo "[issue] PR: $pr"
echo "[issue] 병합 후 다시 실행하면 다음 이슈를 처리합니다."
