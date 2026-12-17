package NotesHub.mapper;

import NotesHub.dto.response.TagDto;
import NotesHub.entity.Tag;
import org.springframework.stereotype.Component;

@Component
public class TagMapper {
	public TagDto toDto(Tag tag) {
		return new TagDto(tag.getId(), tag.getName());
	}
}
