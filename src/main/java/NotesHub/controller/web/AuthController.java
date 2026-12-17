package NotesHub.controller.web;

import NotesHub.dto.request.RegisterRequest;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

	private final UserService userService;

	@GetMapping("/login")
	public String login(@AuthenticationPrincipal AppUserPrincipal principal) {
		if (principal != null) {
			return "redirect:/notes";
		}
		return "auth/login";
	}

	@GetMapping("/register")
	public String registerForm(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
		if (principal != null) {
			return "redirect:/notes";
		}
		model.addAttribute("registerRequest", new RegisterRequest());
		return "auth/register";
	}

	@PostMapping("/register")
	public String register(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
			BindingResult bindingResult) {
		if (bindingResult.hasErrors()) {
			return "auth/register";
		}
		try {
			userService.register(request);
		} catch (DuplicateResourceException exception) {
			bindingResult.rejectValue("username", "duplicate", exception.getMessage());
			return "auth/register";
		}
		return "redirect:/login?registered";
	}

	@GetMapping("/access-denied")
	public String accessDenied(HttpServletResponse response) {
		response.setStatus(HttpStatus.FORBIDDEN.value());
		return "error/403";
	}
}
