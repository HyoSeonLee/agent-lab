package com.hslee.agentlab.member;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 이슈 #19 인수 테스트: 회원 등록 빈 값 차단 (POST /api/members)
 *
 * 빈 값은 필드 누락, 빈 문자열, 공백만 있는 문자열이다.
 * 회원 수 유지는 저장 상태를 확인해야 하므로, 서비스와 저장소를 mock으로 바꾸지 않고 실제 빈을 가져온다.
 * 저장소가 테스트 간에 공유되므로 테스트마다 다른 이메일을 쓰고, 회원 수는 증감으로 비교한다.
 */
@WebMvcTest(MemberController.class)
@Import({MemberService.class, MemberRepository.class})
class MemberBlankFieldAcceptanceTest {

	@Autowired
	private MockMvc mockMvc;

	// 완료 조건: 이름이 빈 값이면 400 + INVALID_MEMBER_REQUEST
	@ParameterizedTest
	@ValueSource(strings = {
		"{\"email\":\"name-missing@example.com\"}",
		"{\"name\":\"\",\"email\":\"name-empty@example.com\"}",
		"{\"name\":\"   \",\"email\":\"name-spaces@example.com\"}"
	})
	void registerBlankNameReturns400(String body) throws Exception {
		register(body)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_MEMBER_REQUEST"))
			.andExpect(jsonPath("$.message").isNotEmpty());
	}

	// 완료 조건: 이메일이 빈 값이면 400 + INVALID_MEMBER_REQUEST
	@ParameterizedTest
	@ValueSource(strings = {
		"{\"name\":\"kim\"}",
		"{\"name\":\"kim\",\"email\":\"\"}",
		"{\"name\":\"kim\",\"email\":\"   \"}"
	})
	void registerBlankEmailReturns400(String body) throws Exception {
		register(body)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_MEMBER_REQUEST"))
			.andExpect(jsonPath("$.message").isNotEmpty());
	}

	// 완료 조건: 빈 값으로 거부되면 회원 수가 늘지 않는다
	@ParameterizedTest
	@ValueSource(strings = {
		"{\"email\":\"count-missing@example.com\"}",
		"{\"name\":\"\",\"email\":\"count-empty@example.com\"}",
		"{\"name\":\"   \",\"email\":\"count-spaces@example.com\"}",
		"{\"name\":\"lee\"}",
		"{\"name\":\"lee\",\"email\":\"\"}",
		"{\"name\":\"lee\",\"email\":\"   \"}"
	})
	void rejectedBlankFieldDoesNotIncreaseMemberCount(String body) throws Exception {
		int before = countMembers();

		register(body).andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/members/count"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.count").value(before));
	}

	// 완료 조건: 이름과 이메일이 모두 있으면 기존처럼 201 + 등록된 회원
	@Test
	void registerWithNameAndEmailReturns201WithMember() throws Exception {
		register("{\"name\":\"kim\",\"email\":\"valid@example.com\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.name").value("kim"))
			.andExpect(jsonPath("$.email").value("valid@example.com"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	private ResultActions register(String body) throws Exception {
		return mockMvc.perform(post("/api/members")
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));
	}

	private int countMembers() throws Exception {
		String body = mockMvc.perform(get("/api/members/count"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.count");
	}

}
