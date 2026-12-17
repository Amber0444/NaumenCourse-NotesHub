package NotesHub.dto.response;

import lombok.Value;

import java.time.LocalDateTime;
import java.util.Set;

@Value
public class NoteDto {

	Long id;
	String title;
	String content;
	boolean pinned;
	LocalDateTime createdAt;
	LocalDateTime updatedAt;
	Long ownerId;
	String ownerUsername;
	Set<TagDto> tags;
}
