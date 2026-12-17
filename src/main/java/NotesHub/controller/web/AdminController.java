package NotesHub.controller.web;

import NotesHub.exception.InvalidOperationException;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.NoteService;
import NotesHub.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

	private final UserService userService;
	private final NoteService noteService;

	@GetMapping("/users")
	public String users(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			Model model) {
		model.addAttribute("users", userService.listUsers(page, size));
		return "admin/users";
	}

	@PostMapping("/users/{id}/enabled")
	public String setEnabled(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@RequestParam boolean enabled,
			RedirectAttributes redirect) {
		try {
			userService.setUserEnabled(id, enabled, principal.getId());
			redirect.addFlashAttribute("success",
					enabled ? "Пользователь разблокирован" : "Пользователь заблокирован");
		} catch (InvalidOperationException exception) {
			redirect.addFlashAttribute("error", exception.getMessage());
		}
		return "redirect:/admin/users";
	}

	@GetMapping("/notes")
	public String notes(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String q,
			Model model) {
		model.addAttribute("notes", noteService.listAllNotes(null, q, page, size));
		model.addAttribute("query", q == null ? "" : q);
		return "admin/notes";
	}
}
