package com.hslee.agentlab.member;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 이슈 #4 인수 테스트 (컨트롤러 계층)
 * 회원 정지·해제 API: PATCH /api/members/{id}/suspend, PATCH /api/members/{id}/activate
 */
@WebMvcTest(MemberController.class)
class MemberSuspendControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MemberService memberService;

	// 완료 조건: ACTIVE 회원에게 suspend 호출 시 200 + status SUSPENDED
	@Test
	void suspendActiveMemberReturns200WithSuspendedStatus() throws Exception {
		given(memberService.suspend(1L))
			.willReturn(new Member(1L, "홍길동", "hong@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(patch("/api/members/1/suspend"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.status").value("SUSPENDED"));

		then(memberService).should().suspend(1L);
	}

	// 완료 조건: 없는 id로 suspend 호출 시 404 + MEMBER_NOT_FOUND
	@Test
	void suspendReturns404WhenMemberNotFound() throws Exception {
		given(memberService.suspend(999L)).willThrow(new MemberNotFoundException(999L));

		mockMvc.perform(patch("/api/members/999/suspend"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"))
			.andExpect(jsonPath("$.message").value("회원을 찾을 수 없습니다. id=999"));
	}

	// 완료 조건: 정지해도 응답의 id, name, email은 정지 전과 같다
	@Test
	void suspendKeepsIdNameEmailInResponse() throws Exception {
		given(memberService.suspend(1L))
			.willReturn(new Member(1L, "홍길동", "hong@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(patch("/api/members/1/suspend"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("홍길동"))
			.andExpect(jsonPath("$.email").value("hong@example.com"))
			.andExpect(jsonPath("$.status").value("SUSPENDED"));
	}

	// 완료 조건: 이미 SUSPENDED인 회원에게 suspend 재호출 시 200 + status SUSPENDED
	@Test
	void suspendAlreadySuspendedMemberReturns200() throws Exception {
		given(memberService.suspend(2L))
			.willReturn(new Member(2L, "kim", "kim@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(patch("/api/members/2/suspend"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("SUSPENDED"));

		mockMvc.perform(patch("/api/members/2/suspend"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(2))
			.andExpect(jsonPath("$.status").value("SUSPENDED"));
	}

	// 완료 조건: SUSPENDED 회원에게 activate 호출 시 200 + status ACTIVE
	@Test
	void activateSuspendedMemberReturns200WithActiveStatus() throws Exception {
		given(memberService.activate(2L))
			.willReturn(new Member(2L, "kim", "kim@example.com", MemberStatus.ACTIVE));

		mockMvc.perform(patch("/api/members/2/activate"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(2))
			.andExpect(jsonPath("$.name").value("kim"))
			.andExpect(jsonPath("$.email").value("kim@example.com"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));

		then(memberService).should().activate(2L);
	}

	// 완료 조건: 없는 id로 activate 호출 시 404 + MEMBER_NOT_FOUND
	@Test
	void activateReturns404WhenMemberNotFound() throws Exception {
		given(memberService.activate(999L)).willThrow(new MemberNotFoundException(999L));

		mockMvc.perform(patch("/api/members/999/activate"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"))
			.andExpect(jsonPath("$.message").value("회원을 찾을 수 없습니다. id=999"));
	}

	// 완료 조건: 정지된 회원도 GET 단건 조회는 200
	@Test
	void getSuspendedMemberReturns200() throws Exception {
		given(memberService.getMember(2L))
			.willReturn(new Member(2L, "kim", "kim@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(get("/api/members/2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(2))
			.andExpect(jsonPath("$.name").value("kim"))
			.andExpect(jsonPath("$.email").value("kim@example.com"))
			.andExpect(jsonPath("$.status").value("SUSPENDED"));
	}

	// 완료 조건: 정지된 회원도 DELETE는 기존과 같은 성공 응답(204)
	@Test
	void deleteSuspendedMemberReturns204() throws Exception {
		given(memberService.suspend(2L))
			.willReturn(new Member(2L, "kim", "kim@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(patch("/api/members/2/suspend"))
			.andExpect(status().isOk());

		mockMvc.perform(delete("/api/members/2"))
			.andExpect(status().isNoContent());

		then(memberService).should().deleteMember(2L);
	}

	// 잘못된 입력: id에 문자열
	@Test
	void suspendReturns400WhenIdIsNotNumber() throws Exception {
		mockMvc.perform(patch("/api/members/abc/suspend"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void activateReturns400WhenIdIsNotNumber() throws Exception {
		mockMvc.perform(patch("/api/members/abc/activate"))
			.andExpect(status().isBadRequest());
	}

}
