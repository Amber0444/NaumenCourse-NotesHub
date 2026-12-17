package NotesHub.controller.api;

import NotesHub.dto.response.ApiError;
import NotesHub.dto.response.FieldErrorItem;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.exception.InvalidOperationException;
import NotesHub.exception.InvalidPasswordException;
import NotesHub.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@RestControllerAdvice(basePackages = "NotesHub.controller.api")
@Slf4j
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorItem> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorItem(error.getField(), error.getDefaultMessage()))
				.toList();
		return build(HttpStatus.BAD_REQUEST, "Ошибка валидации", "Некорректные данные запроса",
				request, fieldErrors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException exception,
			HttpServletRequest request) {
		List<FieldErrorItem> fieldErrors = exception.getConstraintViolations().stream()
				.map(violation -> new FieldErrorItem(violation.getPropertyPath().toString(),
						violation.getMessage()))
				.toList();
		return build(HttpStatus.BAD_REQUEST, "Ошибка валидации", "Некорректные параметры запроса",
				request, fieldErrors);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException exception,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Некорректный запрос", "Не удалось прочитать тело запроса",
				request, null);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Некорректный запрос",
				"Неверное значение параметра «" + exception.getName() + "»", request, null);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException exception,
			HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "Не найдено", exception.getMessage(), request, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException exception,
			HttpServletRequest request) {
		log.warn("Отказ в доступе: {} {} — {}", request.getMethod(), request.getRequestURI(),
				exception.getMessage());
		return build(HttpStatus.FORBIDDEN, "Доступ запрещён", exception.getMessage(), request, null);
	}

	@ExceptionHandler(DuplicateResourceException.class)
	public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException exception,
			HttpServletRequest request) {
		return build(HttpStatus.CONFLICT, "Конфликт", exception.getMessage(), request, null);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException exception,
			HttpServletRequest request) {
		log.warn("Нарушение целостности данных: {}", exception.getMostSpecificCause().getMessage());
		return build(HttpStatus.CONFLICT, "Конфликт", "Нарушение уникальности данных", request, null);
	}

	@ExceptionHandler({InvalidOperationException.class, InvalidPasswordException.class})
	public ResponseEntity<ApiError> handleInvalidOperation(RuntimeException exception,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Некорректная операция", exception.getMessage(), request, null);
	}

	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<ApiError> handleDisabled(DisabledException exception, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "Доступ запрещён", "Учётная запись заблокирована",
				request, null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException exception,
			HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "Не авторизован", "Неверное имя пользователя или пароль",
				request, null);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException exception,
			HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "Не найдено", "Ресурс не найден", request, null);
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String error, String message,
			HttpServletRequest request, List<FieldErrorItem> fieldErrors) {
		ApiError body = fieldErrors == null || fieldErrors.isEmpty()
				? ApiError.of(status.value(), error, message, request.getRequestURI())
				: ApiError.withFieldErrors(status.value(), error, message, request.getRequestURI(), fieldErrors);
		return ResponseEntity.status(status).body(body);
	}
}
