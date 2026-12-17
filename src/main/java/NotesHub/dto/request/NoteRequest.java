package NotesHub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
public class NoteRequest {

	@NotBlank(message = "Заголовок не должен быть пустым")
	@Size(max = 200, message = "Заголовок не должен превышать 200 символов")
	private String title;

	@Size(max = 100_000, message = "Текст заметки не должен превышать 100000 символов")
	private String content = "";

	private Set<@NotNull(message = "Идентификатор тега не должен быть пустым") Long> tagIds = new LinkedHashSet<>();
}
