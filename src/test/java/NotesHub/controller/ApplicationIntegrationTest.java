package NotesHub.controller;

import NotesHub.entity.Note;
import NotesHub.entity.Role;
import NotesHub.entity.Tag;
import NotesHub.entity.User;
import NotesHub.repository.NoteRepository;
import NotesHub.repository.TagRepository;
import NotesHub.repository.UserRepository;
import NotesHub.security.AppUserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private NoteRepository noteRepository;

	@Autowired
	private TagRepository tagRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void loginPageIsPublicAndContainsCsrfToken() throws Exception {
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(view().name("auth/login"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
	}

	@Test
	void registerPageIsPublic() throws Exception {
		mockMvc.perform(get("/register"))
				.andExpect(status().isOk())
				.andExpect(view().name("auth/register"));
	}

	@Test
	void protectedPageRedirectsAnonymousUserToLogin() throws Exception {
		mockMvc.perform(get("/notes"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
	}

	@Test
	void anonymousApiRequestReturnsJson401() throws Exception {
		mockMvc.perform(get("/api/notes"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.message").value("Требуется аутентификация"));
	}

	@Test
	void userPagesRenderAndShowOwnNotesAndTags() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		Tag tag = saveTag("дом", alice);
		Note note = saveNote("Купить продукты", "Молоко и хлеб", alice, tag);
		AppUserPrincipal principal = new AppUserPrincipal(alice);

		mockMvc.perform(get("/notes").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(view().name("notes/list"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Купить продукты")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("дом")));

		mockMvc.perform(get("/notes").param("q", "молоко").param("tagId", tag.getId().toString())
						.with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Купить продукты")));

		mockMvc.perform(get("/notes").param("q", "несуществующий").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Заметок не найдено")));

		mockMvc.perform(get("/notes/new").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(view().name("notes/form"));

		mockMvc.perform(get("/notes/{id}/edit", note.getId()).with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(view().name("notes/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Купить продукты")));

		mockMvc.perform(get("/tags").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(view().name("tags/list"));

		mockMvc.perform(get("/account/password").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(view().name("account/password"));
	}

	@Test
	void adminPagesRenderForAdminAndAreForbiddenForUser() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		User admin = saveUser("admin", "password123", Role.ADMIN);
		saveNote("Заметка Алисы", "Текст", alice);
		AppUserPrincipal userPrincipal = new AppUserPrincipal(alice);
		AppUserPrincipal adminPrincipal = new AppUserPrincipal(admin);

		mockMvc.perform(get("/admin/users").with(user(userPrincipal)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/access-denied"));

		mockMvc.perform(get("/admin/users").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/users"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("alice")));

		mockMvc.perform(get("/admin/notes").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/notes"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Заметка Алисы")));

		mockMvc.perform(get("/api/admin/users").with(user(userPrincipal)))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(403));

		mockMvc.perform(get("/api/admin/users").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].username").exists());
	}

	@Test
	void adminCanBlockUserAndBlockedUserCannotLogin() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		User admin = saveUser("admin", "password123", Role.ADMIN);
		AppUserPrincipal adminPrincipal = new AppUserPrincipal(admin);

		mockMvc.perform(patch("/api/admin/users/{id}/enabled", alice.getId())
						.with(user(adminPrincipal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"enabled\":false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(false));

		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								Map.of("username", "alice", "password", "password123"))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Учётная запись заблокирована"));
	}

	@Test
	void creatingNoteThroughFormPersistsNoteWithTag() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		Tag tag = saveTag("покупки", alice);
		AppUserPrincipal principal = new AppUserPrincipal(alice);

		mockMvc.perform(post("/notes")
						.with(user(principal))
						.with(csrf())
						.param("title", "Список дел")
						.param("content", "Позвонить маме")
						.param("tagIds", tag.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/notes"));

		Note created = noteRepository.findAll().stream()
				.filter(note -> "Список дел".equals(note.getTitle()))
				.findFirst()
				.orElseThrow();
		assertThat(created.getOwner().getId()).isEqualTo(alice.getId());
		assertThat(created.getTags()).extracting(Tag::getName).containsExactly("покупки");
	}

	@Test
	void postWithoutCsrfTokenIsRejected() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		AppUserPrincipal principal = new AppUserPrincipal(alice);

		mockMvc.perform(post("/notes")
						.with(user(principal))
						.param("title", "Без CSRF"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/access-denied"));

		assertThat(noteRepository.findAll()).extracting(Note::getTitle).doesNotContain("Без CSRF");
	}

	@Test
	void apiLoginStoresSessionAndAllowsAccessToCurrentUser() throws Exception {
		saveUser("alice", "password123", Role.USER);

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								Map.of("username", "alice", "password", "password123"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertThat(session).isNotNull();

		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice"));
	}

	@Test
	void apiLoginRejectsWrongPassword() throws Exception {
		saveUser("alice", "password123", Role.USER);

		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								Map.of("username", "alice", "password", "wrong-password"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void formLoginAuthenticatesUser() throws Exception {
		saveUser("alice", "password123", Role.USER);

		mockMvc.perform(formLogin()
						.user("alice")
						.password("password123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/notes"));
	}

	@Test
	void apiNotesCrudFlowAndOwnershipCheck() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		User bob = saveUser("bob", "password123", Role.USER);
		Tag tag = saveTag("дом", alice);
		AppUserPrincipal alicePrincipal = new AppUserPrincipal(alice);
		AppUserPrincipal bobPrincipal = new AppUserPrincipal(bob);

		MvcResult createResult = mockMvc.perform(post("/api/notes")
						.with(user(alicePrincipal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(Map.of(
								"title", "Купить продукты",
								"content", "Молоко",
								"tagIds", Set.of(tag.getId())))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("Купить продукты"))
				.andExpect(jsonPath("$.tags[0].name").value("дом"))
				.andReturn();
		long noteId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(get("/api/notes").param("q", "продукты").param("tagId", tag.getId().toString())
						.with(user(alicePrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].title").value("Купить продукты"));

		mockMvc.perform(get("/api/notes/{id}", noteId).with(user(bobPrincipal)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403));

		mockMvc.perform(post("/api/notes")
						.with(user(alicePrincipal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("title"));
	}

	@Test
	void deletingTagThroughApiRemovesItFromNote() throws Exception {
		User alice = saveUser("alice", "password123", Role.USER);
		AppUserPrincipal principal = new AppUserPrincipal(alice);

		MvcResult tagResult = mockMvc.perform(post("/api/tags")
						.with(user(principal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"дом\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("дом"))
				.andReturn();
		long tagId = objectMapper.readTree(tagResult.getResponse().getContentAsString()).get("id").asLong();

		MvcResult noteResult = mockMvc.perform(post("/api/notes")
						.with(user(principal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(Map.of(
								"title", "Заметка с тегом",
								"content", "Текст",
								"tagIds", Set.of(tagId)))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tags[0].id").value(tagId))
				.andReturn();
		long noteId = objectMapper.readTree(noteResult.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(delete("/api/tags/{id}", tagId).with(user(principal)).with(csrf()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/notes/{id}", noteId).with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags").isEmpty());
		assertThat(tagRepository.findById(tagId)).isEmpty();
	}

	private User saveUser(String username, String rawPassword, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash(passwordEncoder.encode(rawPassword));
		user.setRole(role);
		user.setEnabled(true);
		return userRepository.saveAndFlush(user);
	}

	private Tag saveTag(String name, User owner) {
		Tag tag = new Tag();
		tag.setName(name);
		tag.setOwner(owner);
		return tagRepository.saveAndFlush(tag);
	}

	private Note saveNote(String title, String content, User owner, Tag... tags) {
		Note note = new Note();
		note.setTitle(title);
		note.setContent(content);
		note.setOwner(owner);
		note.setTags(new LinkedHashSet<>(Set.of(tags)));
		return noteRepository.saveAndFlush(note);
	}
}
