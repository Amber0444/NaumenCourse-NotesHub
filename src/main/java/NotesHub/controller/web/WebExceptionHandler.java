package NotesHub.controller.web;

import NotesHub.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(basePackages = "NotesHub.controller.web")
@Slf4j
public class WebExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public String handleNotFound(ResourceNotFoundException exception, HttpServletResponse response, Model model) {
		response.setStatus(HttpStatus.NOT_FOUND.value());
		model.addAttribute("message", exception.getMessage());
		return "error/404";
	}

	@ExceptionHandler(AccessDeniedException.class)
	public String handleAccessDenied(AccessDeniedException exception, HttpServletResponse response, Model model) {
		log.warn("Отказ в доступе в MVC-запросе: {}", exception.getMessage());
		response.setStatus(HttpStatus.FORBIDDEN.value());
		model.addAttribute("message", "У вас нет прав на выполнение этой операции");
		return "error/403";
	}
}
