package NotesHub.service;

import NotesHub.dto.request.NoteRequest;
import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.PageResponse;
import NotesHub.entity.Note;
import NotesHub.entity.Tag;
import NotesHub.entity.User;
import NotesHub.exception.ResourceNotFoundException;
import NotesHub.mapper.NoteMapper;
import NotesHub.repository.NoteRepository;
import NotesHub.repository.TagRepository;
import NotesHub.repository.UserRepository;
import NotesHub.util.PageUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NoteService {

	private static final Sort NOTE_SORT = Sort.by(
			Sort.Order.desc("pinned"),
			Sort.Order.desc("updatedAt"),
			Sort.Order.desc("id"));

	private final NoteRepository noteRepository;
	private final TagRepository tagRepository;
	private final UserRepository userRepository;
	private final NoteMapper noteMapper;

	@Transactional(readOnly = true)
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public PageResponse<NoteDto> listMyNotes(Long ownerId, Long tagId, String query, int page, int size) {
		Pageable pageable = PageUtils.pageable(page, size, NOTE_SORT);
		Page<Note> notes = noteRepository.searchByOwner(ownerId, tagId, normalizeQuery(query), pageable);
		return PageResponse.of(notes.map(noteMapper::toDto));
	}

	@Transactional(readOnly = true)
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto getNote(Long noteId, Long ownerId) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		return noteMapper.toDto(note);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto createNote(Long ownerId, NoteRequest request) {
		User owner = findUser(ownerId);
		Note note = new Note();
		note.setOwner(owner);
		note.setTitle(request.getTitle().trim());
		note.setContent(normalizeContent(request.getContent()));
		note.setPinned(false);
		note.setTags(resolveTags(ownerId, request.getTagIds()));
		Note saved = noteRepository.saveAndFlush(note);
		log.info("Пользователь {} создал заметку id={}", ownerId, saved.getId());
		return noteMapper.toDto(saved);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto updateNote(Long noteId, Long ownerId, NoteRequest request) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		note.setTitle(request.getTitle().trim());
		note.setContent(normalizeContent(request.getContent()));
		note.setTags(resolveTags(ownerId, request.getTagIds()));
		Note saved = noteRepository.saveAndFlush(note);
		log.info("Пользователь {} обновил заметку id={}", ownerId, saved.getId());
		return noteMapper.toDto(saved);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public void deleteNote(Long noteId, Long ownerId) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		noteRepository.delete(note);
		log.info("Пользователь {} удалил заметку id={}", ownerId, noteId);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto setPinned(Long noteId, Long ownerId, boolean pinned) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		note.setPinned(pinned);
		Note saved = noteRepository.saveAndFlush(note);
		return noteMapper.toDto(saved);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto togglePinned(Long noteId, Long ownerId) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		note.setPinned(!note.isPinned());
		Note saved = noteRepository.saveAndFlush(note);
		return noteMapper.toDto(saved);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto addTag(Long noteId, Long tagId, Long ownerId) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		Tag tag = findTag(tagId);
		assertTagOwner(tag, ownerId);
		if (note.getTags().add(tag)) {
			note = noteRepository.saveAndFlush(note);
		}
		return noteMapper.toDto(note);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public NoteDto removeTag(Long noteId, Long tagId, Long ownerId) {
		Note note = findNote(noteId);
		assertOwner(note, ownerId);
		Tag tag = findTag(tagId);
		assertTagOwner(tag, ownerId);
		if (note.getTags().remove(tag)) {
			note = noteRepository.saveAndFlush(note);
		}
		return noteMapper.toDto(note);
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasRole('ADMIN')")
	public PageResponse<NoteDto> listAllNotes(Long tagId, String query, int page, int size) {
		Pageable pageable = PageUtils.pageable(page, size, NOTE_SORT);
		Page<Note> notes = noteRepository.searchAll(tagId, normalizeQuery(query), pageable);
		return PageResponse.of(notes.map(noteMapper::toDto));
	}

	private Note findNote(Long noteId) {
		return noteRepository.findById(noteId)
				.orElseThrow(() -> new ResourceNotFoundException("Заметка не найдена: id=" + noteId));
	}

	private Tag findTag(Long tagId) {
		return tagRepository.findById(tagId)
				.orElseThrow(() -> new ResourceNotFoundException("Тег не найден: id=" + tagId));
	}

	private User findUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: id=" + userId));
	}

	private void assertOwner(Note note, Long ownerId) {
		if (note.getOwner() == null || !Objects.equals(note.getOwner().getId(), ownerId)) {
			throw new AccessDeniedException("Нет доступа к заметке id=" + note.getId());
		}
	}

	private void assertTagOwner(Tag tag, Long ownerId) {
		if (tag.getOwner() == null || !Objects.equals(tag.getOwner().getId(), ownerId)) {
			throw new AccessDeniedException("Нет доступа к тегу id=" + tag.getId());
		}
	}

	private Set<Tag> resolveTags(Long ownerId, Set<Long> tagIds) {
		if (tagIds == null || tagIds.isEmpty()) {
			return new LinkedHashSet<>();
		}
		Set<Tag> tags = tagRepository.findAllById(tagIds).stream()
				.collect(Collectors.toCollection(LinkedHashSet::new));
		Set<Long> foundIds = tags.stream().map(Tag::getId).collect(Collectors.toSet());
		for (Long tagId : tagIds) {
			if (!foundIds.contains(tagId)) {
				throw new ResourceNotFoundException("Тег не найден: id=" + tagId);
			}
		}
		for (Tag tag : tags) {
			assertTagOwner(tag, ownerId);
		}
		return tags;
	}

	private String normalizeQuery(String query) {
		return query == null ? "" : query.trim();
	}

	private String normalizeContent(String content) {
		return content == null ? "" : content;
	}
}
