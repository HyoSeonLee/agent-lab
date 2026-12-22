# 허용 목록 프록시: 루프 컨테이너가 인터넷으로 나가는 유일한 통로
FROM ubuntu:24.04
RUN apt-get update \
 && apt-get install -y --no-install-recommends squid \
 && rm -rf /var/lib/apt/lists/*
COPY squid.conf allowed.txt /etc/squid/
CMD ["squid", "-N", "-f", "/etc/squid/squid.conf"]
