package NotesHub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

	@NotBlank(message = "Имя пользователя не должно быть пустым")
	@Pattern(regexp = "^[\\p{L}\\p{N}_.-]{3,50}$",
			message = "Имя пользователя должно содержать от 3 до 50 букв, цифр, «_», «.», «-»")
	private String username;

	@NotBlank(message = "Пароль не должен быть пустым")
	@Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
	private String password;
}
