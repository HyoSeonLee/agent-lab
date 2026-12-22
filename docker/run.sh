#!/usr/bin/env bash
# 내 PC에서 실행: 허용 목록 프록시를 켜고, 인터넷이 막힌 네트워크에서 루프 컨테이너를 돌린다
# 사용: bash docker/run.sh [명령...]   (명령이 없으면 이슈 루프)
set -euo pipefail
export MSYS_NO_PATHCONV=1            # Git Bash가 컨테이너 경로를 바꾸지 않게 함
CONF="$HOME/.agent-lab"
winpath() { cygpath -m "$1" 2>/dev/null || echo "$1"; }
[ $# -gt 0 ] || set -- bash loop/run-issue.sh
mkdir -p "$CONF/out"

# 이전 실행이 아직 돌고 있으면 겹쳐 돌지 않는다
if [ -n "$(docker ps -q -f 'name=^loop-run$')" ]; then
  echo "[run] 이전 실행이 진행 중 → 종료"; exit 0
fi

# 프록시: 기본 네트워크(인터넷)와 내부 네트워크 양쪽에 연결
docker network inspect loop-internal >/dev/null 2>&1 || docker network create --internal loop-internal >/dev/null
docker rm -f loop-proxy >/dev/null 2>&1 || true
trap 'docker rm -f loop-proxy >/dev/null 2>&1 || true' EXIT
docker run -d --name loop-proxy agent-lab-proxy >/dev/null
docker network connect loop-internal loop-proxy
for _ in $(seq 20); do
  docker exec loop-proxy bash -c '</dev/tcp/127.0.0.1/3128' 2>/dev/null && break
  sleep 0.5
done

# 루프: 내부 네트워크에만 연결 → 프록시를 거치지 않으면 밖으로 나갈 수 없다
rc=0
docker run --rm --name loop-run --network loop-internal \
  --env-file "$(winpath "$CONF/loop.env")" \
  -e HTTPS_PROXY=http://loop-proxy:3128 -e HTTP_PROXY=http://loop-proxy:3128 \
  -e JAVA_TOOL_OPTIONS="-Dhttps.proxyHost=loop-proxy -Dhttps.proxyPort=3128" \
  -v agent-gradle:/home/agent/.gradle \
  -v "$(winpath "$CONF/out")":/out \
  agent-lab-loop "$@" < /dev/null || rc=$?

# 프록시 기록 저장, 막힌 접속 요약
log="$CONF/out/proxy-$(date +%Y%m%d-%H%M%S).log"
docker exec loop-proxy cat /var/log/squid/access.log > "$log" 2>/dev/null || true
echo "[run] 막힌 접속:"
grep DENIED "$log" | awk '{print "  " $7}' | sort | uniq -c || true
exit "$rc"
