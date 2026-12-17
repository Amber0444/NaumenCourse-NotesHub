package NotesHub.controller.api;

import NotesHub.dto.request.EnabledRequest;
import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.PageResponse;
import NotesHub.dto.response.UserDto;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.NoteService;
import NotesHub.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminApiController {

	private final UserService userService;
	private final NoteService noteService;

	@GetMapping("/users")
	public PageResponse<UserDto> listUsers(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return userService.listUsers(page, size);
	}

	@PatchMapping("/users/{id}/enabled")
	public UserDto setEnabled(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@Valid @RequestBody EnabledRequest request) {
		return userService.setUserEnabled(id, request.getEnabled(), principal.getId());
	}

	@GetMapping("/notes")
	public PageResponse<NoteDto> listNotes(@RequestParam(required = false) Long tagId,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return noteService.listAllNotes(tagId, q, page, size);
	}
}
