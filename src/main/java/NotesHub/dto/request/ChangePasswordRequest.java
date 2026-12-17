package NotesHub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequest {

	@NotBlank(message = "Введите текущий пароль")
	private String currentPassword;

	@NotBlank(message = "Введите новый пароль")
	@Size(min = 8, max = 72, message = "Новый пароль должен содержать от 8 до 72 символов")
	private String newPassword;
}
