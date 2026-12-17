package NotesHub.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EnabledRequest {

	@NotNull(message = "Признак доступности обязателен")
	private Boolean enabled;
}
