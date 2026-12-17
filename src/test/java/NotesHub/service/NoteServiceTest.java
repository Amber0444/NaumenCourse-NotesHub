package NotesHub.service;

import NotesHub.dto.request.NoteRequest;
import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.PageResponse;
import NotesHub.entity.Note;
import NotesHub.entity.Role;
import NotesHub.entity.Tag;
import NotesHub.entity.User;
import NotesHub.exception.ResourceNotFoundException;
import NotesHub.mapper.NoteMapper;
import NotesHub.mapper.TagMapper;
import NotesHub.repository.NoteRepository;
import NotesHub.repository.TagRepository;
import NotesHub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

	@Mock
	private NoteRepository noteRepository;

	@Mock
	private TagRepository tagRepository;

	@Mock
	private UserRepository userRepository;

	private NoteService noteService;

	private User owner;
	private User otherUser;

	@BeforeEach
	void setUp() {
		noteService = new NoteService(noteRepository, tagRepository, userRepository,
				new NoteMapper(new TagMapper()));
		owner = user(1L, "alice");
		otherUser = user(2L, "bob");
	}

	@Test
	void createNoteSavesTrimmedNoteWithOwnerTags() {
		Tag tag = tag(10L, "дом", owner);
		when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
		when(tagRepository.findAllById(anyIterable())).thenReturn(List.of(tag));
		when(noteRepository.saveAndFlush(any(Note.class))).thenAnswer(invocation -> {
			Note saved = invocation.getArgument(0);
			saved.setId(100L);
			return saved;
		});
		NoteRequest request = noteRequest("  Купить продукты  ", "Молоко, хлеб", Set.of(10L));

		NoteDto result = noteService.createNote(1L, request);

		assertThat(result.getId()).isEqualTo(100L);
		assertThat(result.getTitle()).isEqualTo("Купить продукты");
		assertThat(result.getContent()).isEqualTo("Молоко, хлеб");
		assertThat(result.getOwnerId()).isEqualTo(1L);
		assertThat(result.getOwnerUsername()).isEqualTo("alice");
		assertThat(result.getTags()).extracting("name").containsExactly("дом");
		assertThat(result.isPinned()).isFalse();
		verify(noteRepository).saveAndFlush(any(Note.class));
	}

	@Test
	void createNoteRejectsTagOwnedByAnotherUser() {
		Tag foreignTag = tag(11L, "чужой", otherUser);
		when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
		when(tagRepository.findAllById(anyIterable())).thenReturn(List.of(foreignTag));

		assertThatThrownBy(() -> noteService.createNote(1L, noteRequest("Заметка", "текст", Set.of(11L))))
				.isInstanceOf(AccessDeniedException.class);
		verify(noteRepository, never()).saveAndFlush(any(Note.class));
	}

	@Test
	void createNoteFailsWhenOwnerNotFound() {
		when(userRepository.findById(1L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> noteService.createNote(1L, noteRequest("Заметка", "текст", Set.of())))
				.isInstanceOf(ResourceNotFoundException.class);
		verify(noteRepository, never()).saveAndFlush(any(Note.class));
	}

	@Test
	void createNoteFailsWhenTagDoesNotExist() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
		when(tagRepository.findAllById(anyIterable())).thenReturn(List.of());

		assertThatThrownBy(() -> noteService.createNote(1L, noteRequest("Заметка", "текст", Set.of(999L))))
				.isInstanceOf(ResourceNotFoundException.class);
		verify(noteRepository, never()).saveAndFlush(any(Note.class));
	}

	@Test
	void getNoteReturnsNoteOfOwner() {
		Note note = note(100L, "Заметка", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		NoteDto result = noteService.getNote(100L, 1L);

		assertThat(result.getId()).isEqualTo(100L);
		assertThat(result.getTitle()).isEqualTo("Заметка");
	}

	@Test
	void getNoteThrowsAccessDeniedForAnotherUsersNote() {
		Note note = note(100L, "Чужая заметка", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThatThrownBy(() -> noteService.getNote(100L, 2L))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getNoteThrowsNotFoundForMissingNote() {
		when(noteRepository.findById(100L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> noteService.getNote(100L, 1L))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void updateNoteReplacesTitleContentAndTags() {
		Tag oldTag = tag(10L, "старый", owner);
		Tag newTag = tag(11L, "новый", owner);
		Note note = note(100L, "Старый заголовок", owner, oldTag);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(tagRepository.findAllById(anyIterable())).thenReturn(List.of(newTag));
		when(noteRepository.saveAndFlush(note)).thenReturn(note);
		NoteRequest request = noteRequest("Новый заголовок", "Новый текст", Set.of(11L));

		NoteDto result = noteService.updateNote(100L, 1L, request);

		assertThat(result.getTitle()).isEqualTo("Новый заголовок");
		assertThat(result.getContent()).isEqualTo("Новый текст");
		assertThat(result.getTags()).extracting("name").containsExactly("новый");
		assertThat(note.getTags()).containsExactly(newTag);
		verify(noteRepository).saveAndFlush(note);
	}

	@Test
	void updateNoteThrowsAccessDeniedForAnotherUsersNote() {
		Note note = note(100L, "Чужая заметка", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThatThrownBy(() -> noteService.updateNote(100L, 2L, noteRequest("Заголовок", "", Set.of())))
				.isInstanceOf(AccessDeniedException.class);
		verify(noteRepository, never()).saveAndFlush(any(Note.class));
	}

	@Test
	void deleteNoteDeletesOwnNote() {
		Note note = note(100L, "Заметка", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		noteService.deleteNote(100L, 1L);

		verify(noteRepository).delete(note);
	}

	@Test
	void deleteNoteThrowsAccessDeniedForAnotherUsersNote() {
		Note note = note(100L, "Чужая заметка", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThatThrownBy(() -> noteService.deleteNote(100L, 2L))
				.isInstanceOf(AccessDeniedException.class);
		verify(noteRepository, never()).delete(any(Note.class));
	}

	@Test
	void togglePinnedFlipsFlagOfOwnNote() {
		Note note = note(100L, "Заметка", owner);
		note.setPinned(false);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(noteRepository.saveAndFlush(note)).thenReturn(note);

		NoteDto result = noteService.togglePinned(100L, 1L);

		assertThat(result.isPinned()).isTrue();
		assertThat(note.isPinned()).isTrue();
		verify(noteRepository).saveAndFlush(note);
	}

	@Test
	void setPinnedSetsRequestedState() {
		Note note = note(100L, "Заметка", owner);
		note.setPinned(true);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(noteRepository.saveAndFlush(note)).thenReturn(note);

		NoteDto result = noteService.setPinned(100L, 1L, false);

		assertThat(result.isPinned()).isFalse();
		verify(noteRepository).saveAndFlush(note);
	}

	@Test
	void addTagAttachesOwnersTag() {
		Note note = note(100L, "Заметка", owner);
		Tag tag = tag(10L, "дом", owner);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));
		when(noteRepository.saveAndFlush(note)).thenReturn(note);

		NoteDto result = noteService.addTag(100L, 10L, 1L);

		assertThat(result.getTags()).extracting("name").containsExactly("дом");
		assertThat(note.getTags()).contains(tag);
		verify(noteRepository).saveAndFlush(note);
	}

	@Test
	void addTagRejectsForeignTag() {
		Note note = note(100L, "Заметка", owner);
		Tag foreignTag = tag(10L, "чужой", otherUser);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(tagRepository.findById(10L)).thenReturn(Optional.of(foreignTag));

		assertThatThrownBy(() -> noteService.addTag(100L, 10L, 1L))
				.isInstanceOf(AccessDeniedException.class);
		assertThat(note.getTags()).isEmpty();
		verify(noteRepository, never()).saveAndFlush(any(Note.class));
	}

	@Test
	void removeTagDetachesOwnersTag() {
		Tag tag = tag(10L, "дом", owner);
		Note note = note(100L, "Заметка", owner, tag);
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));
		when(noteRepository.saveAndFlush(note)).thenReturn(note);

		NoteDto result = noteService.removeTag(100L, 10L, 1L);

		assertThat(result.getTags()).isEmpty();
		assertThat(note.getTags()).isEmpty();
		verify(noteRepository).saveAndFlush(note);
	}

	@Test
	void listMyNotesNormalizesPagingAndSearch() {
		Note note = note(100L, "Купить продукты", owner);
		when(noteRepository.searchByOwner(eq(1L), eq(5L), eq("молоко"), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(note), PageRequest.of(0, 10), 1));

		PageResponse<NoteDto> result = noteService.listMyNotes(1L, 5L, "  молоко  ", -1, 1000);

		assertThat(result.getContent()).extracting(NoteDto::getTitle).containsExactly("Купить продукты");
		assertThat(result.getTotalElements()).isEqualTo(1);
		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		verify(noteRepository).searchByOwner(eq(1L), eq(5L), eq("молоко"), pageableCaptor.capture());
		Pageable pageable = pageableCaptor.getValue();
		assertThat(pageable.getPageNumber()).isZero();
		assertThat(pageable.getPageSize()).isEqualTo(100);
		assertThat(pageable.getSort().getOrderFor("pinned")).isNotNull();
		assertThat(pageable.getSort().getOrderFor("pinned").getDirection()).isEqualTo(Sort.Direction.DESC);
	}

	@Test
	void listAllNotesDelegatesToAdminQuery() {
		Note note = note(100L, "Заметка", owner);
		when(noteRepository.searchAll(eq(null), eq("запрос"), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(note), PageRequest.of(0, 10), 1));

		PageResponse<NoteDto> result = noteService.listAllNotes(null, " запрос ", 0, 10);

		assertThat(result.getContent()).hasSize(1);
		verify(noteRepository).searchAll(eq(null), eq("запрос"), any(Pageable.class));
	}

	private User user(Long id, String username) {
		User user = new User();
		user.setId(id);
		user.setUsername(username);
		user.setRole(Role.USER);
		user.setEnabled(true);
		return user;
	}

	private Tag tag(Long id, String name, User owner) {
		Tag tag = new Tag();
		tag.setId(id);
		tag.setName(name);
		tag.setOwner(owner);
		return tag;
	}

	private Note note(Long id, String title, User owner, Tag... tags) {
		Note note = new Note();
		note.setId(id);
		note.setTitle(title);
		note.setContent("Текст заметки");
		note.setOwner(owner);
		note.setCreatedAt(LocalDateTime.now());
		note.setUpdatedAt(LocalDateTime.now());
		note.setTags(new LinkedHashSet<>(List.of(tags)));
		return note;
	}

	private NoteRequest noteRequest(String title, String content, Set<Long> tagIds) {
		NoteRequest request = new NoteRequest();
		request.setTitle(title);
		request.setContent(content);
		request.setTagIds(tagIds);
		return request;
	}
}
