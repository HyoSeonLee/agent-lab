package com.hslee.agentlab.member;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 이슈 #15 인수 테스트: 이메일 중복 등록 차단 (POST /api/members)
 *
 * 회원 수 유지와 삭제 후 재등록은 저장 상태를 확인해야 하므로,
 * 서비스와 저장소를 mock으로 바꾸지 않고 실제 빈을 가져온다.
 * 저장소가 테스트 간에 공유되므로 테스트마다 다른 이메일을 쓰고, 회원 수는 증감으로 비교한다.
 */
@WebMvcTest(MemberController.class)
@Import({MemberService.class, MemberRepository.class})
class MemberDuplicateEmailAcceptanceTest {

	@Autowired
	private MockMvc mockMvc;

	// 완료 조건: 이미 등록된 이메일로 POST /api/members를 호출하면 409 + EMAIL_ALREADY_EXISTS
	@Test
	void registerDuplicateEmailReturns409() throws Exception {
		register("kim", "duplicate@example.com").andExpect(status().isCreated());

		register("lee", "duplicate@example.com")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"))
			.andExpect(jsonPath("$.message").isNotEmpty());
	}

	// 완료 조건: 중복으로 거부되면 회원 수가 늘지 않는다
	@Test
	void rejectedDuplicateDoesNotIncreaseMemberCount() throws Exception {
		register("kim", "count@example.com").andExpect(status().isCreated());
		int before = countMembers();

		register("lee", "count@example.com").andExpect(status().isConflict());

		mockMvc.perform(get("/api/members/count"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.count").value(before));
	}

	// 완료 조건: 등록되지 않은 이메일이면 기존처럼 201 + 등록된 회원
	@Test
	void registerNewEmailReturns201WithMember() throws Exception {
		register("kim", "first@example.com").andExpect(status().isCreated());

		register("lee", "second@example.com")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.name").value("lee"))
			.andExpect(jsonPath("$.email").value("second@example.com"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	// 완료 조건: 회원을 삭제한 뒤에는 같은 이메일로 다시 등록할 수 있다
	@Test
	void registerSameEmailAfterDeleteReturns201() throws Exception {
		String body = register("kim", "reuse@example.com")
			.andExpect(status().isCreated())
			.andReturn().getResponse().getContentAsString();
		int id = JsonPath.read(body, "$.id");

		mockMvc.perform(delete("/api/members/{id}", id))
			.andExpect(status().isNoContent());

		register("lee", "reuse@example.com")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.name").value("lee"))
			.andExpect(jsonPath("$.email").value("reuse@example.com"));
	}

	private ResultActions register(String name, String email) throws Exception {
		return mockMvc.perform(post("/api/members")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"name\":\"%s\",\"email\":\"%s\"}".formatted(name, email)));
	}

	private int countMembers() throws Exception {
		String body = mockMvc.perform(get("/api/members/count"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.count");
	}

}
