# 루프 실행용 이미지: JDK 21 + git + gh + Claude Code, 일반 사용자(agent)로 실행
FROM eclipse-temurin:21-jdk

RUN apt-get update \
 && apt-get install -y --no-install-recommends git gh curl ca-certificates jq \
 && rm -rf /var/lib/apt/lists/* \
 && useradd -m -s /bin/bash agent

COPY --chmod=755 entrypoint.sh /usr/local/bin/entrypoint.sh

USER agent
WORKDIR /home/agent
ENV PATH="/home/agent/.local/bin:${PATH}" \
    DISABLE_AUTOUPDATER=1 \
    ANTHROPIC_MODEL=claude-opus-5-6 \
    CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1 \
    TZ=Asia/Seoul

# 공식 문서의 리눅스 권장 설치 방식(네이티브 설치). ~/.local/bin/claude 에 설치됨
RUN curl -fsSL https://claude.ai/install.sh | bash \
 && mkdir -p /home/agent/.gradle

ENTRYPOINT ["entrypoint.sh"]
CMD ["bash"]
