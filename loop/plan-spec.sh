#!/usr/bin/env bash
# 7회차: 목표 한 줄 → 스펙 초안 작성 (사람이 검토·커밋해야 다음 단계 진행)
set -u
cd "$(dirname "$0")/.." || exit 1
goal="${1:?사용법: loop/plan-spec.sh \"목표 한 줄\" 스펙이름}"
name="${2:?스펙 이름(영문 소문자, 예: member-status)이 필요합니다}"
spec="docs/specs/$name.md"
mkdir -p docs/specs build/plan
[ -e "$spec" ] && { echo "[plan] $spec 이 이미 있음 → 종료"; exit 1; }

claude -p "목표: $goal

이 저장소의 코드를 읽고, 위 목표의 스펙 문서를 $spec 에 작성해.
섹션: 1. 목표와 범위(포함/제외) 2. API 계약(메서드, 경로, 요청·응답, 상태 코드) 3. 규칙 4. 완료 조건(테스트 하나로 참·거짓을 가릴 수 있는 문장, 번호 목록) 5. 미결 사항(판단할 수 없는 것은 추측하지 말고 질문으로 남길 것)
규칙: 기존 API와 기존 테스트의 동작은 바꾸지 않는 범위로 설계할 것. 무엇을 할지만 쓰고 소스 파일 경로는 쓰지 말 것. 코드는 수정하지 말고 스펙 파일 하나만 만들 것. 문서 어디에도 @claude 문자열을 쓰지 말 것." \
  --allowedTools "Read,Glob,Grep,Edit(./docs/specs/**)" \
  --max-turns 20 --max-budget-usd 1 \
  --output-format json < /dev/null > "build/plan/$name-spec.json"

cost=$(grep -o '"total_cost_usd":[0-9.]*' "build/plan/$name-spec.json" | cut -d: -f2)
if [ -f "$spec" ]; then
  echo "[plan] 스펙 초안: $spec (비용 \$${cost:-?})"
  echo "[plan] 검토·수정 후 커밋하세요. 다음: loop/plan-issues.sh $name"
else
  echo "[plan] 스펙 파일이 만들어지지 않음 → build/plan/$name-spec.json 확인"; exit 1
fi
