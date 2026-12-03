package com.hslee.agentlab.member;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 이슈 #3 인수 테스트 (도메인·서비스 계층)
 * - 완료 조건: id, name, email만으로 만든 회원 객체의 상태는 ACTIVE다.
 * - 완료 조건: POST /api/members로 등록한 회원의 status는 ACTIVE다. (서비스 계층 저장 결과 검증)
 */
class MemberStatusTest {

	private MemberRepository memberRepository;
	private MemberService memberService;

	@BeforeEach
	void setUp() {
		memberRepository = new MemberRepository();
		memberService = new MemberService(memberRepository);
	}

	@Test
	void memberCreatedWithIdNameEmailIsActive() {
		Member member = new Member(1L, "홍길동", "hong@example.com");

		assertThat(member.status()).isEqualTo(MemberStatus.ACTIVE);
	}

	@Test
	void memberCreatedWithIdNameEmailKeepsExistingFields() {
		Member member = new Member(1L, "홍길동", "hong@example.com");

		assertThat(member.id()).isEqualTo(1L);
		assertThat(member.name()).isEqualTo("홍길동");
		assertThat(member.email()).isEqualTo("hong@example.com");
	}

	@Test
	void registeredMemberIsActive() {
		Member registered = memberService.register("kim", "kim@example.com");

		assertThat(registered.status()).isEqualTo(MemberStatus.ACTIVE);
	}

	@Test
	void registeredMemberIsStoredAsActive() {
		Member registered = memberService.register("kim", "kim@example.com");

		assertThat(memberService.getMember(registered.id()).status())
			.isEqualTo(MemberStatus.ACTIVE);
	}

}
