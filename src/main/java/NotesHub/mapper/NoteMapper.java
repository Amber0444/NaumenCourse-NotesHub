package NotesHub.mapper;

import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.TagDto;
import NotesHub.entity.Note;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Comparator;

@Component
@RequiredArgsConstructor
public class NoteMapper {

	private final TagMapper tagMapper;

	public NoteDto toDto(Note note) {
		Set<TagDto> tags = new LinkedHashSet<>();
		note.getTags().stream()
				.sorted(Comparator.comparing(tag -> tag.getName(), String.CASE_INSENSITIVE_ORDER))
				.forEach(tag -> tags.add(tagMapper.toDto(tag)));
		return new NoteDto(
				note.getId(),
				note.getTitle(),
				note.getContent(),
				note.isPinned(),
				note.getCreatedAt(),
				note.getUpdatedAt(),
				note.getOwner().getId(),
				note.getOwner().getUsername(),
				tags);
	}
}
