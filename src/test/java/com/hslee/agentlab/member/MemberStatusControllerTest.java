package com.hslee.agentlab.member;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 이슈 #3 인수 테스트 (컨트롤러 계층)
 * - 완료 조건: POST /api/members로 등록한 회원의 응답 status는 ACTIVE다.
 * - 완료 조건: 회원 응답 JSON에 status 필드가 포함된다.
 */
@WebMvcTest(MemberController.class)
class MemberStatusControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MemberService memberService;

	@Test
	void registerMemberResponseStatusIsActive() throws Exception {
		given(memberService.register("kim", "kim@example.com"))
			.willReturn(new Member(1L, "kim", "kim@example.com"));

		mockMvc.perform(post("/api/members")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"kim\",\"email\":\"kim@example.com\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("kim"))
			.andExpect(jsonPath("$.email").value("kim@example.com"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void memberResponseContainsStatusField() throws Exception {
		given(memberService.getMember(1L))
			.willReturn(new Member(1L, "홍길동", "hong@example.com"));

		mockMvc.perform(get("/api/members/1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("홍길동"))
			.andExpect(jsonPath("$.email").value("hong@example.com"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void memberResponseStatusReflectsMemberState() throws Exception {
		given(memberService.getMember(2L))
			.willReturn(new Member(2L, "kim", "kim@example.com", MemberStatus.SUSPENDED));

		mockMvc.perform(get("/api/members/2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(2))
			.andExpect(jsonPath("$.status").value("SUSPENDED"));
	}

	@Test
	void memberListResponseContainsStatusField() throws Exception {
		given(memberService.getMembers())
			.willReturn(List.of(new Member(1L, "홍길동", "hong@example.com")));

		mockMvc.perform(get("/api/members"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[0].status").value("ACTIVE"));
	}

}
