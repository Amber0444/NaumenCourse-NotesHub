package NotesHub.controller.api;

import NotesHub.dto.request.TagRequest;
import NotesHub.dto.response.TagDto;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.TagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagApiController {

	private final TagService tagService;

	@GetMapping
	public List<TagDto> list(@AuthenticationPrincipal AppUserPrincipal principal) {
		return tagService.listTags(principal.getId());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TagDto create(@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @RequestBody TagRequest request) {
		return tagService.createTag(principal.getId(), request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long id) {
		tagService.deleteTag(id, principal.getId());
	}
}
