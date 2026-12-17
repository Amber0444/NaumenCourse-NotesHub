package NotesHub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TagRequest {

	@NotBlank(message = "Название тега не должно быть пустым")
	@Size(max = 50, message = "Название тега не должно превышать 50 символов")
	private String name;
}
