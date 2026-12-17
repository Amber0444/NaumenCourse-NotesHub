package NotesHub.service;

import NotesHub.dto.request.ChangePasswordRequest;
import NotesHub.dto.request.RegisterRequest;
import NotesHub.dto.response.PageResponse;
import NotesHub.dto.response.UserDto;
import NotesHub.entity.Role;
import NotesHub.entity.User;
import NotesHub.exception.DuplicateResourceException;
import NotesHub.exception.InvalidOperationException;
import NotesHub.exception.InvalidPasswordException;
import NotesHub.exception.ResourceNotFoundException;
import NotesHub.mapper.UserMapper;
import NotesHub.repository.UserRepository;
import NotesHub.util.PageUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;

	@Transactional
	public UserDto register(RegisterRequest request) {
		String username = request.getUsername().trim();
		if (userRepository.existsByUsername(username)) {
			throw new DuplicateResourceException("Пользователь с именем «" + username + "» уже существует");
		}
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
		user.setRole(Role.USER);
		user.setEnabled(true);
		User saved = userRepository.save(user);
		log.info("Зарегистрирован пользователь {}", saved.getUsername());
		return userMapper.toDto(saved);
	}

	@Transactional(readOnly = true)
	@PreAuthorize("@securityService.isCurrentUser(#userId)")
	public UserDto getUser(Long userId) {
		return userMapper.toDto(findUser(userId));
	}

	@Transactional
	@PreAuthorize("@securityService.isCurrentUser(#userId)")
	public void changePassword(Long userId, ChangePasswordRequest request) {
		User user = findUser(userId);
		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
			throw new InvalidPasswordException("Текущий пароль указан неверно");
		}
		if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
			throw new InvalidOperationException("Новый пароль должен отличаться от текущего");
		}
		user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
		userRepository.save(user);
		log.info("Пользователь {} сменил пароль", user.getUsername());
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasRole('ADMIN')")
	public PageResponse<UserDto> listUsers(int page, int size) {
		Pageable pageable = PageUtils.pageable(page, size, Sort.by(Sort.Direction.ASC, "username"));
		Page<User> users = userRepository.findAll(pageable);
		return PageResponse.of(users.map(userMapper::toDto));
	}

	@Transactional
	@PreAuthorize("hasRole('ADMIN')")
	public UserDto setUserEnabled(Long targetUserId, boolean enabled, Long actingAdminId) {
		User user = findUser(targetUserId);
		if (!enabled && Objects.equals(user.getId(), actingAdminId)) {
			throw new InvalidOperationException("Нельзя заблокировать собственную учётную запись");
		}
		user.setEnabled(enabled);
		userRepository.save(user);
		log.info("Администратор {} изменил доступ пользователя {}: enabled={}",
				actingAdminId, user.getUsername(), enabled);
		return userMapper.toDto(user);
	}

	private User findUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: id=" + userId));
	}
}
