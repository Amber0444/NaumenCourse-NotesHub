package NotesHub.controller.web;

import NotesHub.dto.request.ChangePasswordRequest;
import NotesHub.exception.InvalidOperationException;
import NotesHub.exception.InvalidPasswordException;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

	private final UserService userService;

	@GetMapping("/password")
	public String changePasswordForm(Model model) {
		model.addAttribute("passwordForm", new ChangePasswordRequest());
		return "account/password";
	}

	@PostMapping("/password")
	public String changePassword(@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @ModelAttribute("passwordForm") ChangePasswordRequest form,
			BindingResult bindingResult,
			RedirectAttributes redirect) {
		if (bindingResult.hasErrors()) {
			return "account/password";
		}
		try {
			userService.changePassword(principal.getId(), form);
		} catch (InvalidPasswordException exception) {
			bindingResult.rejectValue("currentPassword", "invalid", exception.getMessage());
			return "account/password";
		} catch (InvalidOperationException exception) {
			bindingResult.rejectValue("newPassword", "invalid", exception.getMessage());
			return "account/password";
		}
		redirect.addFlashAttribute("success", "Пароль успешно изменён");
		return "redirect:/notes";
	}
}
