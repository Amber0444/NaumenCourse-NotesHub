package NotesHub.dto.response;

import NotesHub.entity.Role;
import lombok.Value;

import java.time.LocalDateTime;

@Value
public class UserDto {

	Long id;
	String username;
	Role role;
	boolean enabled;
	LocalDateTime createdAt;
}
