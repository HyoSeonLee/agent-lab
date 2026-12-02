#!/usr/bin/env bash
# 7회차: 커밋된 스펙 → 이슈 파일 생성·검사(검토용) → --create 때만 GitHub 등록
set -u
cd "$(dirname "$0")/.." || exit 1
name="${1:?사용법: loop/plan-issues.sh 스펙이름 [--create]}"
mode="${2:-}"
spec="docs/specs/$name.md"
dir="build/plan/$name"

check() {   # 이슈 파일 형식·금지어 검사
  local ok=0 f
  files=( "$dir"/[0-9][0-9]-*.md )
  [ -e "${files[0]}" ] || { echo "[plan] 이슈 파일 없음: $dir"; return 1; }
  for f in "${files[@]}"; do
    head -1 "$f" | grep -q '^# ' || { echo "[plan] 제목 없음: $f"; ok=1; }
    grep -q '^## 완료 조건' "$f"  || { echo "[plan] 완료 조건 없음: $f"; ok=1; }
    grep -q '^- \[ \] ' "$f"      || { echo "[plan] 체크리스트 없음: $f"; ok=1; }
    ! grep -q '@claude' "$f"      || { echo "[plan] 금지어 @claude: $f"; ok=1; }
  done
  return $ok
}

if [ "$mode" != "--create" ]; then
  # 1) 생성: 사람이 검토·커밋한 스펙만 사용
  if ! git ls-files --error-unmatch "$spec" >/dev/null 2>&1 || [ -n "$(git status --porcelain -- "$spec")" ]; then
    echo "[plan] $spec 이 커밋되지 않음 → 검토·커밋 후 실행"; exit 1
  fi
  rm -rf "$dir"; mkdir -p "$dir"
  claude -p "$spec 를 읽고, 구현 이슈를 파일 하나에 하나씩 $dir/ 아래에 01-영문요약.md, 02-영문요약.md 형식으로 만들어.
각 파일 형식: 1행 '# 이슈 제목' / 2행 '선행: [01]'처럼 먼저 끝나야 하는 이슈 번호(자기보다 앞 번호만, 없으면 '선행: 없음') / '## 내용' 아래 할 일 2~3줄 / '## 완료 조건' 아래 스펙의 완료 조건 중 이 이슈에 해당하는 것을 '- [ ] ' 체크리스트로 그대로 옮김 / 마지막 줄 '스펙: $spec'
규칙: 이슈 하나는 엔드포인트나 규칙 하나 정도로 작게. 여러 이슈가 같은 파일을 크게 고치지 않게. 스펙의 완료 조건은 빠짐없이 어느 한 이슈에 들어가게. 소스 파일 경로는 쓰지 말 것. $dir 밖의 파일은 만들거나 고치지 말 것. 어디에도 @claude 문자열을 쓰지 말 것." \
    --allowedTools "Read,Glob,Grep,Edit(./build/plan/**)" \
    --max-turns 15 --max-budget-usd 1 \
    --output-format json < /dev/null > "build/plan/$name-issues.json"
  cost=$(grep -o '"total_cost_usd":[0-9.]*' "build/plan/$name-issues.json" | cut -d: -f2)
  echo "[plan] 이슈 파일 생성 (비용 \$${cost:-?})"
  check || { echo "[plan] 검사 실패 → 파일을 고치거나 다시 실행"; exit 1; }
  for f in "${files[@]}"; do echo "  $(basename "$f"): $(head -1 "$f" | sed 's/^# //')"; done
  echo "[plan] 검사 통과. 파일 검토 후 등록: loop/plan-issues.sh $name --create"
  exit 0
fi

# 2) 등록: 사람이 본 파일 그대로 등록 (Claude 호출 없음)
[ -e "$dir/.created" ] && { echo "[plan] 이미 등록함 → 종료"; exit 1; }
check || exit 1
declare -A num
for f in "${files[@]}"; do
  key=$(basename "$f" | cut -c1-2)
  title=$(head -1 "$f" | sed 's/^# //')
  body=$(tail -n +2 "$f")
  for k in "${!num[@]}"; do body=${body//\[$k\]/#${num[$k]}}; done   # [01] → #이슈번호
  url=$(gh issue create --title "$title" --body "$body" --label "agent:proposed") \
    || { echo "[plan] 등록 실패: $f"; exit 1; }
  num[$key]=${url##*/}
  echo "[plan] #${num[$key]} $title"
done
touch "$dir/.created"
