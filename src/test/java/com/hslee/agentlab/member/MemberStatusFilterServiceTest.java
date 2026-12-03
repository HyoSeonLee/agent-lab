package com.hslee.agentlab.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 이슈 #5 인수 테스트 (서비스·도메인 계층, 실제 메모리 저장소 사용)
 * 상태별 목록 필터링·id 오름차순 정렬과 status 문자열 변환 규칙을 검증한다.
 */
class MemberStatusFilterServiceTest {

	private MemberService memberService;

	private Member hong;
	private Member kim;
	private Member lee;
	private Member park;

	@BeforeEach
	void setUp() {
		memberService = new MemberService(new MemberRepository());
		hong = memberService.register("홍길동", "hong@example.com");
		kim = memberService.register("kim", "kim@example.com");
		lee = memberService.register("lee", "lee@example.com");
		park = memberService.register("park", "park@example.com");
	}

	// 완료 조건: status=SUSPENDED는 정지된 회원만 id 오름차순으로 반환한다
	@Test
	void getMembersByStatusSuspendedReturnsOnlySuspendedInIdOrder() {
		// 정지 순서를 id 역순으로 해서 정렬이 정지 순서가 아닌 id 기준임을 확인
		memberService.suspend(lee.id());
		memberService.suspend(hong.id());

		List<Member> result = memberService.getMembersByStatus(MemberStatus.SUSPENDED);

		assertThat(result).extracting(Member::id).containsExactly(hong.id(), lee.id());
		assertThat(result).allMatch(m -> m.status() == MemberStatus.SUSPENDED);
	}

	// 완료 조건: status=ACTIVE는 정상 회원만 id 오름차순으로 반환한다
	@Test
	void getMembersByStatusActiveReturnsOnlyActiveInIdOrder() {
		memberService.suspend(hong.id());
		memberService.suspend(lee.id());

		List<Member> result = memberService.getMembersByStatus(MemberStatus.ACTIVE);

		assertThat(result).extracting(Member::id).containsExactly(kim.id(), park.id());
		assertThat(result).allMatch(m -> m.status() == MemberStatus.ACTIVE);
	}

	// 완료 조건: 해당 상태의 회원이 없으면 빈 목록
	@Test
	void getMembersByStatusSuspendedReturnsEmptyWhenNoSuspendedMember() {
		assertThat(memberService.getMembersByStatus(MemberStatus.SUSPENDED)).isEmpty();
	}

	// 보강: 정지 후 해제된 회원은 SUSPENDED 필터에서 빠지고 ACTIVE 필터에 포함된다
	@Test
	void activatedMemberMovesBackToActiveFilter() {
		memberService.suspend(kim.id());
		memberService.activate(kim.id());

		assertThat(memberService.getMembersByStatus(MemberStatus.SUSPENDED)).isEmpty();
		assertThat(memberService.getMembersByStatus(MemberStatus.ACTIVE))
			.extracting(Member::id)
			.containsExactly(hong.id(), kim.id(), lee.id(), park.id());
	}

	// 완료 조건: status 없이 조회하면 상태와 관계없이 전체 회원(id 오름차순)
	@Test
	void getMembersReturnsAllMembersRegardlessOfStatus() {
		memberService.suspend(hong.id());
		memberService.suspend(park.id());

		assertThat(memberService.getMembers())
			.extracting(Member::id)
			.containsExactly(hong.id(), kim.id(), lee.id(), park.id());
	}

	// 완료 조건: 대문자 ACTIVE, SUSPENDED는 허용된다
	@Test
	void fromAcceptsUppercaseValues() {
		assertThat(MemberStatus.from("ACTIVE")).isEqualTo(MemberStatus.ACTIVE);
		assertThat(MemberStatus.from("SUSPENDED")).isEqualTo(MemberStatus.SUSPENDED);
	}

	// 완료 조건: status=UNKNOWN은 기능별 전용 예외(400 INVALID_MEMBER_STATUS 흐름)
	@Test
	void fromThrowsInvalidMemberStatusExceptionForUnknownValue() {
		assertThatThrownBy(() -> MemberStatus.from("UNKNOWN"))
			.isInstanceOf(InvalidMemberStatusException.class);
	}

	// 완료 조건: status=suspended(소문자)는 기능별 전용 예외(400 INVALID_MEMBER_STATUS 흐름)
	@Test
	void fromThrowsInvalidMemberStatusExceptionForLowercaseValue() {
		assertThatThrownBy(() -> MemberStatus.from("suspended"))
			.isInstanceOf(InvalidMemberStatusException.class);
		assertThatThrownBy(() -> MemberStatus.from("Active"))
			.isInstanceOf(InvalidMemberStatusException.class);
	}

}
