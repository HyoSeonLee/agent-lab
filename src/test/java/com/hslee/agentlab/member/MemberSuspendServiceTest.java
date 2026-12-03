package com.hslee.agentlab.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 이슈 #4 인수 테스트 (서비스 계층, 실제 메모리 저장소 사용)
 * 정지·해제의 상태 변경, 필드 보존, 멱등성, 404 흐름을 검증한다.
 */
class MemberSuspendServiceTest {

	private MemberRepository memberRepository;
	private MemberService memberService;

	@BeforeEach
	void setUp() {
		memberRepository = new MemberRepository();
		memberService = new MemberService(memberRepository);
	}

	// 완료 조건: ACTIVE 회원 정지 시 status가 SUSPENDED
	@Test
	void suspendChangesActiveMemberToSuspended() {
		Member saved = memberService.register("홍길동", "hong@example.com");

		Member suspended = memberService.suspend(saved.id());

		assertThat(suspended.status()).isEqualTo(MemberStatus.SUSPENDED);
		assertThat(memberService.getMember(saved.id()).status()).isEqualTo(MemberStatus.SUSPENDED);
	}

	// 완료 조건: 없는 id 정지 시 회원 전용 예외(404 MEMBER_NOT_FOUND 흐름)
	@Test
	void suspendThrowsWhenMemberNotFound() {
		assertThatThrownBy(() -> memberService.suspend(999L))
			.isInstanceOf(MemberNotFoundException.class)
			.hasMessageContaining("id=999");
	}

	// 완료 조건: 정지해도 id, name, email은 정지 전과 같다
	@Test
	void suspendKeepsIdNameEmail() {
		Member before = memberService.register("홍길동", "hong@example.com");

		Member after = memberService.suspend(before.id());

		assertThat(after.id()).isEqualTo(before.id());
		assertThat(after.name()).isEqualTo(before.name());
		assertThat(after.email()).isEqualTo(before.email());
	}

	// 완료 조건: 이미 SUSPENDED인 회원을 다시 정지해도 SUSPENDED 회원 반환(멱등)
	@Test
	void suspendIsIdempotent() {
		Member saved = memberService.register("kim", "kim@example.com");
		Member first = memberService.suspend(saved.id());

		Member second = memberService.suspend(saved.id());

		assertThat(second.status()).isEqualTo(MemberStatus.SUSPENDED);
		assertThat(second).isEqualTo(first);
	}

	// 완료 조건: SUSPENDED 회원 해제 시 status가 ACTIVE
	@Test
	void activateChangesSuspendedMemberToActive() {
		Member saved = memberService.register("kim", "kim@example.com");
		memberService.suspend(saved.id());

		Member activated = memberService.activate(saved.id());

		assertThat(activated.status()).isEqualTo(MemberStatus.ACTIVE);
		assertThat(activated.id()).isEqualTo(saved.id());
		assertThat(activated.name()).isEqualTo("kim");
		assertThat(activated.email()).isEqualTo("kim@example.com");
		assertThat(memberService.getMember(saved.id()).status()).isEqualTo(MemberStatus.ACTIVE);
	}

	// 규칙 12: 이미 ACTIVE인 회원을 해제해도 ACTIVE 회원 반환(멱등)
	@Test
	void activateIsIdempotent() {
		Member saved = memberService.register("kim", "kim@example.com");

		Member activated = memberService.activate(saved.id());

		assertThat(activated).isEqualTo(saved);
	}

	// 완료 조건: 없는 id 해제 시 회원 전용 예외(404 MEMBER_NOT_FOUND 흐름)
	@Test
	void activateThrowsWhenMemberNotFound() {
		assertThatThrownBy(() -> memberService.activate(999L))
			.isInstanceOf(MemberNotFoundException.class)
			.hasMessageContaining("id=999");
	}

	// 완료 조건: 정지된 회원도 단건 조회·삭제 가능
	@Test
	void suspendedMemberCanBeFetchedAndDeleted() {
		Member saved = memberService.register("kim", "kim@example.com");
		memberService.suspend(saved.id());

		assertThat(memberService.getMember(saved.id()).status()).isEqualTo(MemberStatus.SUSPENDED);

		memberService.deleteMember(saved.id());

		assertThat(memberRepository.findById(saved.id())).isEmpty();
	}

}
