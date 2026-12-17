package NotesHub.controller;

import NotesHub.entity.Role;
import NotesHub.entity.User;
import NotesHub.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class CsrfCookieFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void cookieCsrfFlowSupportsLoginAuthenticatedRequestAndLogout() throws Exception {
		User user = new User();
		user.setUsername("alice");
		user.setPasswordHash(passwordEncoder.encode("password123"));
		user.setRole(Role.USER);
		user.setEnabled(true);
		userRepository.saveAndFlush(user);

		MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"))
				.andExpect(jsonPath("$.parameterName").value("_csrf"))
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andReturn();
		Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
		assertThat(csrfCookie).isNotNull();
		String token = json(csrfResult).get("token").asText();
		assertThat(token).isEqualTo(csrfCookie.getValue());

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								Map.of("username", "alice", "password", "password123"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice"))
				.andReturn();
		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertThat(session).isNotNull();

		Cookie rotatedCookie = loginResult.getResponse().getCookie("XSRF-TOKEN");
		assertThat(rotatedCookie).isNotNull();
		assertThat(rotatedCookie.getValue()).isNotEqualTo(csrfCookie.getValue());

		mockMvc.perform(post("/api/tags")
						.session(session)
						.cookie(rotatedCookie)
						.header("X-XSRF-TOKEN", rotatedCookie.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"дом\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("дом"));

		mockMvc.perform(post("/api/tags")
						.session(session)
						.cookie(rotatedCookie)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"покупки\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403));

		mockMvc.perform(post("/api/auth/logout")
						.session(session)
						.cookie(rotatedCookie)
						.header("X-XSRF-TOKEN", rotatedCookie.getValue()))
				.andExpect(status().isNoContent());
	}

	private com.fasterxml.jackson.databind.JsonNode json(MvcResult result) throws Exception {
		return objectMapper.readTree(result.getResponse().getContentAsString());
	}
}
