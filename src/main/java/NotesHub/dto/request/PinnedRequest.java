package NotesHub.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PinnedRequest {

	@NotNull(message = "Признак закрепления обязателен")
	private Boolean pinned;
}
