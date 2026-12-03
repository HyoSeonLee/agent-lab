#!/usr/bin/env bash
input=$(cat)    # Claude Code가 보내는 JSON(stdin)

# 하네스가 붙이는 경로 필드(transcript_path, cwd)는 검사 대상에서 뺀다.
target=$(echo "$input" | sed -E 's/"[a-z_]*(transcript_path|cwd)" *: *"([^"\\]|\\.)*"//g')

# 1) 비밀 파일: .env, certs/, *.key, *.pem을 언급하는 모든 도구 호출 차단
if echo "$target" | grep -qE '\.env\b|certs[/\\]|\.key\b|\.pem\b'; then
  echo "[guard] 비밀 파일(.env, 인증서·개인키)에는 접근할 수 없습니다." >&2
  exit 2
fi

# 2) src/test, .claude 아래: 편집·셸 쓰기 금지. 단 src/test에 "새 파일"을 Write로 만드는 것만 허용(8회차)
if echo "$target" | grep -qE 'src[/\\]+test|\.claude[/\\]'; then
  tool=$(echo "$input" | grep -oE '"tool_name" *: *"[^"]*"' | head -1 | sed -E 's/.*"([^"]*)"$/\1/')
  file=$(echo "$input" | grep -oE '"file_path" *: *"([^"\\]|\\.)*"' | head -1 \
         | sed -E 's/^"file_path" *: *"//; s/"$//' | sed 's/\\\\/\\/g')
  case "$tool" in
    Write)
      upath=$(cygpath -u "$file" 2>/dev/null || echo "$file")
      if echo "$file" | grep -qE '\.claude[/\\]' || ! echo "$file" | grep -qE 'src[/\\]+test' || [ -e "$upath" ]; then
        echo "[guard] 기존 테스트 코드와 하네스 설정(.claude/)은 수정할 수 없습니다. (src/test 새 파일 생성만 허용)" >&2
        exit 2
      fi ;;
    Edit|MultiEdit)
      echo "[guard] 테스트 코드와 하네스 설정(.claude/)은 수정할 수 없습니다." >&2
      exit 2 ;;
    Bash)
      if echo "$target" | grep -qE '>|sed -i|tee |cp |mv |rm '; then
        echo "[guard] 셸 명령으로 테스트 코드나 하네스 설정(.claude/)을 바꿀 수 없습니다." >&2
        exit 2
      fi ;;
  esac
fi
exit 0
