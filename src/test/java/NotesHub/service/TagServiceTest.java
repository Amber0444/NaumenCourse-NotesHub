package NotesHub.service;

import NotesHub.dto.request.TagRequest;
import NotesHub.dto.response.TagDto;
import NotesHub.entity.Note;
import NotesHub.entity.Role;
import NotesHub.entity.Tag;
import NotesHub.entity.User;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.exception.ResourceNotFoundException;
import NotesHub.mapper.TagMapper;
import NotesHub.repository.NoteRepository;
import NotesHub.repository.TagRepository;
import NotesHub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TagServiceTest {

	@Mock
	private TagRepository tagRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private NoteRepository noteRepository;

	private TagService tagService;

	private User owner;
	private User otherUser;

	@BeforeEach
	void setUp() {
		tagService = new TagService(tagRepository, userRepository, noteRepository, new TagMapper());
		owner = user(1L, "alice");
		otherUser = user(2L, "bob");
	}

	@Test
	void listTagsReturnsOwnersTags() {
		when(tagRepository.findAllByOwner_IdOrderByNameAsc(1L))
				.thenReturn(List.of(tag(10L, "дом", owner), tag(11L, "покупки", owner)));

		List<TagDto> result = tagService.listTags(1L);

		assertThat(result).extracting(TagDto::getName).containsExactly("дом", "покупки");
		verify(tagRepository).findAllByOwner_IdOrderByNameAsc(1L);
	}

	@Test
	void createTagTrimsNameAndSaves() {
		when(tagRepository.existsByOwner_IdAndNameIgnoreCase(1L, "дом")).thenReturn(false);
		when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
		when(tagRepository.save(any(Tag.class))).thenAnswer(invocation -> {
			Tag saved = invocation.getArgument(0);
			saved.setId(10L);
			return saved;
		});
		TagRequest request = new TagRequest();
		request.setName("  дом  ");

		TagDto result = tagService.createTag(1L, request);

		assertThat(result.getId()).isEqualTo(10L);
		assertThat(result.getName()).isEqualTo("дом");
		verify(tagRepository).save(any(Tag.class));
	}

	@Test
	void createTagRejectsDuplicateNameIgnoringCase() {
		when(tagRepository.existsByOwner_IdAndNameIgnoreCase(1L, "дом")).thenReturn(true);
		TagRequest request = new TagRequest();
		request.setName("дом");

		assertThatThrownBy(() -> tagService.createTag(1L, request))
				.isInstanceOf(DuplicateResourceException.class);
		verify(tagRepository, never()).save(any(Tag.class));
	}

	@Test
	void createTagFailsWhenOwnerNotFound() {
		when(tagRepository.existsByOwner_IdAndNameIgnoreCase(1L, "дом")).thenReturn(false);
		when(userRepository.findById(1L)).thenReturn(Optional.empty());
		TagRequest request = new TagRequest();
		request.setName("дом");

		assertThatThrownBy(() -> tagService.createTag(1L, request))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void deleteTagRemovesItFromLinkedNotesAndDeletesTag() {
		Tag tag = tag(10L, "дом", owner);
		Note note = note(100L, "Заметка", owner, tag);
		when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));
		when(noteRepository.findAllByTags_Id(10L)).thenReturn(List.of(note));

		tagService.deleteTag(10L, 1L);

		assertThat(note.getTags()).isEmpty();
		verify(tagRepository).delete(tag);
	}

	@Test
	void deleteTagRejectsForeignTag() {
		Tag tag = tag(10L, "чужой", otherUser);
		when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));

		assertThatThrownBy(() -> tagService.deleteTag(10L, 1L))
				.isInstanceOf(AccessDeniedException.class);
		verify(tagRepository, never()).delete(any(Tag.class));
	}

	@Test
	void deleteTagFailsWhenTagNotFound() {
		when(tagRepository.findById(10L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> tagService.deleteTag(10L, 1L))
				.isInstanceOf(ResourceNotFoundException.class);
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
		note.setOwner(owner);
		note.setContent("");
		note.setTags(new LinkedHashSet<>(List.of(tags)));
		return note;
	}
}
