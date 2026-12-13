package com.hslee.agentlab.member;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 이슈 #6 인수 테스트 (컨트롤러 계층)
 * 정지된 회원의 이름 변경 차단: PATCH /api/members/{id}/name
 *
 * 설계 전제
 * - 서비스는 대상이 SUSPENDED면 MemberSuspendedException(id)을 던진다.
 * - GlobalExceptionHandler가 이를 409 {"code": "MEMBER_SUSPENDED", "message": "정지된 회원은 이름을 변경할 수 없습니다. id={id}"}로 바꾼다.
 */
@WebMvcTest(MemberController.class)
class MemberSuspendedRenameControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MemberService memberService;

	// 완료 조건: SUSPENDED 회원에게 PATCH /api/members/{id}/name을 호출하면 409 + MEMBER_SUSPENDED
	@Test
	void renameSuspendedMemberReturns409() throws Exception {
		given(memberService.rename(1L, "lee")).willThrow(new MemberSuspendedException(1L));

		mockMvc.perform(patch("/api/members/1/name")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"lee\"}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("MEMBER_SUSPENDED"))
			.andExpect(jsonPath("$.message").value("정지된 회원은 이름을 변경할 수 없습니다. id=1"));
	}

	// 완료 조건: 정지 후 해제된 회원에게 PATCH /api/members/{id}/name을 호출하면 200 + 바뀐 이름
	@Test
	void renameActivatedMemberReturns200WithNewName() throws Exception {
		given(memberService.rename(1L, "lee"))
			.willReturn(new Member(1L, "lee", "hong@example.com", MemberStatus.ACTIVE));

		mockMvc.perform(patch("/api/members/1/name")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"lee\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("lee"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	// 완료 조건: 없는 id로 PATCH /api/members/{id}/name을 호출하면 여전히 404 + MEMBER_NOT_FOUND
	@Test
	void renameUnknownMemberStillReturns404() throws Exception {
		given(memberService.rename(999L, "lee")).willThrow(new MemberNotFoundException(999L));

		mockMvc.perform(patch("/api/members/999/name")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"lee\"}"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
	}

}
