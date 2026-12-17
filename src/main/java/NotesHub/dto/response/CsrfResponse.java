package NotesHub.dto.response;

import lombok.Value;

@Value
public class CsrfResponse {

	String token;
	String headerName;
	String parameterName;
}
