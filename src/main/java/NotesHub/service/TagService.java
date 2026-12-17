package NotesHub.service;

import NotesHub.dto.request.TagRequest;
import NotesHub.dto.response.TagDto;
import NotesHub.entity.Note;
import NotesHub.entity.Tag;
import NotesHub.entity.User;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.exception.ResourceNotFoundException;
import NotesHub.mapper.TagMapper;
import NotesHub.repository.NoteRepository;
import NotesHub.repository.TagRepository;
import NotesHub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class TagService {

	private final TagRepository tagRepository;
	private final UserRepository userRepository;
	private final NoteRepository noteRepository;
	private final TagMapper tagMapper;

	@Transactional(readOnly = true)
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public List<TagDto> listTags(Long ownerId) {
		return tagRepository.findAllByOwner_IdOrderByNameAsc(ownerId).stream()
				.map(tagMapper::toDto)
				.toList();
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public TagDto createTag(Long ownerId, TagRequest request) {
		String name = request.getName().trim();
		if (tagRepository.existsByOwner_IdAndNameIgnoreCase(ownerId, name)) {
			throw new DuplicateResourceException("Тег «" + name + "» уже существует");
		}
		User owner = userRepository.findById(ownerId)
				.orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: id=" + ownerId));
		Tag tag = new Tag();
		tag.setName(name);
		tag.setOwner(owner);
		Tag saved = tagRepository.save(tag);
		log.info("Пользователь {} создал тег id={} «{}»", ownerId, saved.getId(), saved.getName());
		return tagMapper.toDto(saved);
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#ownerId)")
	public void deleteTag(Long tagId, Long ownerId) {
		Tag tag = tagRepository.findById(tagId)
				.orElseThrow(() -> new ResourceNotFoundException("Тег не найден: id=" + tagId));
		if (tag.getOwner() == null || !Objects.equals(tag.getOwner().getId(), ownerId)) {
			throw new AccessDeniedException("Нет доступа к тегу id=" + tagId);
		}
		for (Note note : noteRepository.findAllByTags_Id(tagId)) {
			note.getTags().remove(tag);
		}
		tagRepository.delete(tag);
		log.info("Пользователь {} удалил тег id={}", ownerId, tagId);
	}
}
