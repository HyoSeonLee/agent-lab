package com.hslee.agentlab.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 이슈 #6 인수 테스트 (서비스 계층, 실제 메모리 저장소 사용)
 * 정지된 회원은 이름을 바꿀 수 없고, 존재 여부 검사가 상태 검사보다 먼저다.
 */
class MemberSuspendedRenameServiceTest {

	private MemberService memberService;

	private Member hong;

	@BeforeEach
	void setUp() {
		memberService = new MemberService(new MemberRepository());
		hong = memberService.register("홍길동", "hong@example.com");
	}

	// 완료 조건: SUSPENDED 회원의 이름 변경은 기능별 전용 예외(409 MEMBER_SUSPENDED 흐름)
	@Test
	void renameSuspendedMemberThrowsMemberSuspendedException() {
		memberService.suspend(hong.id());

		assertThatThrownBy(() -> memberService.rename(hong.id(), "lee"))
			.isInstanceOf(MemberSuspendedException.class)
			.hasMessage("정지된 회원은 이름을 변경할 수 없습니다. id=" + hong.id());
	}

	// 완료 조건: 거부된 요청 후 해당 회원을 조회하면 이름이 요청 전과 같다
	@Test
	void rejectedRenameKeepsOriginalName() {
		memberService.suspend(hong.id());

		assertThatThrownBy(() -> memberService.rename(hong.id(), "lee"))
			.isInstanceOf(MemberSuspendedException.class);

		Member found = memberService.getMember(hong.id());
		assertThat(found.name()).isEqualTo("홍길동");
		assertThat(found.status()).isEqualTo(MemberStatus.SUSPENDED);
	}

	// 완료 조건: 정지 후 해제된 회원은 이름을 바꿀 수 있다
	@Test
	void renameActivatedMemberChangesName() {
		memberService.suspend(hong.id());
		memberService.activate(hong.id());

		Member renamed = memberService.rename(hong.id(), "lee");

		assertThat(renamed.name()).isEqualTo("lee");
		assertThat(renamed.status()).isEqualTo(MemberStatus.ACTIVE);
		assertThat(memberService.getMember(hong.id()).name()).isEqualTo("lee");
	}

	// 완료 조건: 없는 id는 상태 검사 전에 404 흐름(MemberNotFoundException)
	@Test
	void renameUnknownMemberThrowsMemberNotFoundException() {
		assertThatThrownBy(() -> memberService.rename(999L, "lee"))
			.isInstanceOf(MemberNotFoundException.class);
	}

}
