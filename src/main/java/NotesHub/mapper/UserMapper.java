package NotesHub.mapper;

import NotesHub.dto.response.UserDto;
import NotesHub.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
	public UserDto toDto(User user) {
		return new UserDto(
				user.getId(),
				user.getUsername(),
				user.getRole(),
				user.isEnabled(),
				user.getCreatedAt());
	}
}
