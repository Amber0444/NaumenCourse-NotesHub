package NotesHub.controller.api;

import NotesHub.dto.request.NoteRequest;
import NotesHub.dto.request.PinnedRequest;
import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.PageResponse;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.NoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteApiController {

	private final NoteService noteService;

	@GetMapping
	public PageResponse<NoteDto> list(@AuthenticationPrincipal AppUserPrincipal principal,
			@RequestParam(required = false) Long tagId,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return noteService.listMyNotes(principal.getId(), tagId, q, page, size);
	}

	@GetMapping("/{id}")
	public NoteDto get(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
		return noteService.getNote(id, principal.getId());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public NoteDto create(@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody NoteRequest request) {
		return noteService.createNote(principal.getId(), request);
	}

	@PutMapping("/{id}")
	public NoteDto update(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@Valid @RequestBody NoteRequest request) {
		return noteService.updateNote(id, principal.getId(), request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
		noteService.deleteNote(id, principal.getId());
	}

	@PatchMapping("/{id}/pinned")
	public NoteDto setPinned(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@Valid @RequestBody PinnedRequest request) {
		return noteService.setPinned(id, principal.getId(), request.getPinned());
	}

	@PostMapping("/{id}/tags/{tagId}")
	public NoteDto addTag(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@PathVariable Long tagId) {
		return noteService.addTag(id, tagId, principal.getId());
	}

	@DeleteMapping("/{id}/tags/{tagId}")
	public NoteDto removeTag(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@PathVariable Long tagId) {
		return noteService.removeTag(id, tagId, principal.getId());
	}
}
