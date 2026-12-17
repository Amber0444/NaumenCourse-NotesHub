package NotesHub.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {

	private final LocalDateTime timestamp = LocalDateTime.now();
	private final int status;
	private final String error;
	private final String message;
	private final String path;
	private final List<FieldErrorItem> fieldErrors;

	private ApiError(int status, String error, String message, String path, List<FieldErrorItem> fieldErrors) {
		this.status = status;
		this.error = error;
		this.message = message;
		this.path = path;
		this.fieldErrors = fieldErrors;
	}

	public static ApiError of(int status, String error, String message, String path) {
		return new ApiError(status, error, message, path, null);
	}

	public static ApiError withFieldErrors(int status, String error, String message, String path,
			List<FieldErrorItem> fieldErrors) {
		return new ApiError(status, error, message, path, fieldErrors);
	}
}
