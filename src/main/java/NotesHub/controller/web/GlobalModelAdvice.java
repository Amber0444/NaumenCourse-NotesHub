package NotesHub.controller.web;

import NotesHub.entity.Role;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "NotesHub.controller.web")
@RequiredArgsConstructor
public class GlobalModelAdvice {

	private final UserService userService;

	@ModelAttribute
	public void addCurrentUser(Model model, @AuthenticationPrincipal AppUserPrincipal principal) {
		if (principal != null) {
			model.addAttribute("currentUser", userService.getUser(principal.getId()));
			model.addAttribute("isAdmin", principal.getRole() == Role.ADMIN);
		} else {
			model.addAttribute("isAdmin", false);
		}
	}
}
