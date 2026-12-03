package com.hslee.agentlab.member;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 이슈 #5 인수 테스트 (컨트롤러 계층)
 * 회원 목록 조회 status 필터: GET /api/members?status={ACTIVE|SUSPENDED}
 *
 * 설계 전제
 * - status가 없거나 빈 값이면 기존 memberService.getMembers()를 그대로 호출한다(기존 테스트 호환).
 * - status 값이 있으면 MemberStatus.from(String)으로 변환한 뒤 memberService.getMembersByStatus(MemberStatus)를 호출한다.
 * - 허용되지 않은 값이면 InvalidMemberStatusException을 던지고, GlobalExceptionHandler가 400 INVALID_MEMBER_STATUS로 바꾼다.
 */
@WebMvcTest(MemberController.class)
class MemberStatusFilterControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MemberService memberService;

	// 완료 조건: GET /api/members?status=SUSPENDED는 정지된 회원만 id 오름차순으로 반환한다
	@Test
	void filterBySuspendedReturnsOnlySuspendedMembersInIdOrder() throws Exception {
		given(memberService.getMembersByStatus(MemberStatus.SUSPENDED)).willReturn(List.of(
			new Member(1L, "홍길동", "hong@example.com", MemberStatus.SUSPENDED),
			new Member(3L, "lee", "lee@example.com", MemberStatus.SUSPENDED)));

		mockMvc.perform(get("/api/members").param("status", "SUSPENDED"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[0].status").value("SUSPENDED"))
			.andExpect(jsonPath("$[1].id").value(3))
			.andExpect(jsonPath("$[1].status").value("SUSPENDED"));

		then(memberService).should().getMembersByStatus(MemberStatus.SUSPENDED);
		then(memberService).should(never()).getMembers();
	}

	// 완료 조건: GET /api/members?status=ACTIVE는 정상 회원만 id 오름차순으로 반환한다
	@Test
	void filterByActiveReturnsOnlyActiveMembersInIdOrder() throws Exception {
		given(memberService.getMembersByStatus(MemberStatus.ACTIVE)).willReturn(List.of(
			new Member(2L, "kim", "kim@example.com", MemberStatus.ACTIVE),
			new Member(4L, "park", "park@example.com", MemberStatus.ACTIVE)));

		mockMvc.perform(get("/api/members").param("status", "ACTIVE"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].id").value(2))
			.andExpect(jsonPath("$[0].status").value("ACTIVE"))
			.andExpect(jsonPath("$[1].id").value(4))
			.andExpect(jsonPath("$[1].status").value("ACTIVE"));

		then(memberService).should().getMembersByStatus(MemberStatus.ACTIVE);
		then(memberService).should(never()).getMembers();
	}

	// 완료 조건: 해당 상태의 회원이 없으면 status=SUSPENDED는 200과 빈 배열
	@Test
	void filterBySuspendedReturnsEmptyArrayWhenNoMatch() throws Exception {
		given(memberService.getMembersByStatus(MemberStatus.SUSPENDED)).willReturn(List.of());

		mockMvc.perform(get("/api/members").param("status", "SUSPENDED"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$").isArray())
			.andExpect(jsonPath("$", hasSize(0)));
	}

	// 완료 조건: status 파라미터 없이 호출하면 상태와 관계없이 전체 회원 반환
	@Test
	void noStatusParamReturnsAllMembersRegardlessOfStatus() throws Exception {
		given(memberService.getMembers()).willReturn(List.of(
			new Member(1L, "홍길동", "hong@example.com", MemberStatus.SUSPENDED),
			new Member(2L, "kim", "kim@example.com", MemberStatus.ACTIVE),
			new Member(3L, "lee", "lee@example.com", MemberStatus.SUSPENDED)));

		mockMvc.perform(get("/api/members"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(3)))
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[0].status").value("SUSPENDED"))
			.andExpect(jsonPath("$[1].id").value(2))
			.andExpect(jsonPath("$[1].status").value("ACTIVE"))
			.andExpect(jsonPath("$[2].id").value(3))
			.andExpect(jsonPath("$[2].status").value("SUSPENDED"));

		then(memberService).should().getMembers();
	}

	// 완료 조건: GET /api/members?status=(빈 값)은 200과 전체 회원 반환
	@Test
	void emptyStatusParamReturnsAllMembers() throws Exception {
		given(memberService.getMembers()).willReturn(List.of(
			new Member(1L, "홍길동", "hong@example.com", MemberStatus.SUSPENDED),
			new Member(2L, "kim", "kim@example.com", MemberStatus.ACTIVE)));

		mockMvc.perform(get("/api/members?status="))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[1].id").value(2));

		then(memberService).should().getMembers();
	}

	// 완료 조건: GET /api/members?status=UNKNOWN은 400 + INVALID_MEMBER_STATUS
	@Test
	void unknownStatusReturns400() throws Exception {
		mockMvc.perform(get("/api/members").param("status", "UNKNOWN"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_MEMBER_STATUS"))
			.andExpect(jsonPath("$.message").value(not(emptyString())));

		then(memberService).shouldHaveNoInteractions();
	}

	// 완료 조건: GET /api/members?status=suspended(소문자)는 400 + INVALID_MEMBER_STATUS
	@Test
	void lowercaseStatusReturns400() throws Exception {
		mockMvc.perform(get("/api/members").param("status", "suspended"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_MEMBER_STATUS"))
			.andExpect(jsonPath("$.message").value(not(emptyString())));

		then(memberService).shouldHaveNoInteractions();
	}

	// 보강: 소문자 active도 거부된다(대문자만 허용)
	@Test
	void lowercaseActiveStatusReturns400() throws Exception {
		mockMvc.perform(get("/api/members").param("status", "active"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_MEMBER_STATUS"));

		then(memberService).shouldHaveNoInteractions();
	}

}
