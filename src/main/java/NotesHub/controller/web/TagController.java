package NotesHub.controller.web;

import NotesHub.dto.request.TagRequest;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.TagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tags")
@RequiredArgsConstructor
public class TagController {

	private final TagService tagService;

	@GetMapping
	public String list(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
		Long ownerId = principal.getId();
		model.addAttribute("tagForm", new TagRequest());
		model.addAttribute("tags", tagService.listTags(ownerId));
		return "tags/list";
	}

	@PostMapping
	public String create(@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @ModelAttribute("tagForm") TagRequest form,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirect) {
		Long ownerId = principal.getId();
		if (!bindingResult.hasErrors()) {
			try {
				tagService.createTag(ownerId, form);
				redirect.addFlashAttribute("success", "Тег создан");
				return "redirect:/tags";
			} catch (DuplicateResourceException exception) {
				bindingResult.rejectValue("name", "duplicate", exception.getMessage());
			}
		}
		model.addAttribute("tags", tagService.listTags(ownerId));
		return "tags/list";
	}

	@PostMapping("/{id}/delete")
	public String delete(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirect) {
		tagService.deleteTag(id, principal.getId());
		redirect.addFlashAttribute("success", "Тег удалён");
		return "redirect:/tags";
	}
}
