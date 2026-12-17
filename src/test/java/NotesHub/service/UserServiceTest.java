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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	private UserService userService;

	@BeforeEach
	void setUp() {
		userService = new UserService(userRepository, passwordEncoder, new UserMapper());
	}

	@Test
	void registerCreatesEnabledUserWithEncodedPasswordAndUserRole() {
		when(userRepository.existsByUsername("alice")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("bcrypt-hash");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User saved = invocation.getArgument(0);
			saved.setId(1L);
			saved.setCreatedAt(LocalDateTime.now());
			return saved;
		});
		RegisterRequest request = new RegisterRequest();
		request.setUsername("  alice  ");
		request.setPassword("secret123");

		UserDto result = userService.register(request);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getUsername()).isEqualTo("alice");
		assertThat(result.getRole()).isEqualTo(Role.USER);
		assertThat(result.isEnabled()).isTrue();
		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(captor.capture());
		assertThat(captor.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");
		verify(passwordEncoder).encode("secret123");
	}

	@Test
	void registerRejectsDuplicateUsername() {
		when(userRepository.existsByUsername("alice")).thenReturn(true);
		RegisterRequest request = new RegisterRequest();
		request.setUsername("alice");
		request.setPassword("secret123");

		assertThatThrownBy(() -> userService.register(request))
				.isInstanceOf(DuplicateResourceException.class);
		verify(userRepository, never()).save(any(User.class));
		verify(passwordEncoder, never()).encode(any());
	}

	@Test
	void changePasswordVerifiesCurrentAndStoresNewHash() {
		User user = user(1L, "alice", "old-hash");
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("old-pass", "old-hash")).thenReturn(true);
		when(passwordEncoder.matches("new-pass-123", "old-hash")).thenReturn(false);
		when(passwordEncoder.encode("new-pass-123")).thenReturn("new-hash");

		userService.changePassword(1L, passwordRequest("old-pass", "new-pass-123"));

		assertThat(user.getPasswordHash()).isEqualTo("new-hash");
		verify(userRepository).save(user);
	}

	@Test
	void changePasswordRejectsWrongCurrentPassword() {
		User user = user(1L, "alice", "old-hash");
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong-pass", "old-hash")).thenReturn(false);

		assertThatThrownBy(() -> userService.changePassword(1L,
				passwordRequest("wrong-pass", "new-pass-123")))
				.isInstanceOf(InvalidPasswordException.class);
		verify(userRepository, never()).save(any(User.class));
		verify(passwordEncoder, never()).encode(any());
	}

	@Test
	void changePasswordRejectsSamePassword() {
		User user = user(1L, "alice", "old-hash");
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("old-pass", "old-hash")).thenReturn(true);

		assertThatThrownBy(() -> userService.changePassword(1L,
				passwordRequest("old-pass", "old-pass")))
				.isInstanceOf(InvalidOperationException.class);
		verify(passwordEncoder, never()).encode(any());
	}

	@Test
	void setUserEnabledRejectsBlockingOwnAccount() {
		User admin = user(1L, "admin", "hash");
		admin.setRole(Role.ADMIN);
		when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

		assertThatThrownBy(() -> userService.setUserEnabled(1L, false, 1L))
				.isInstanceOf(InvalidOperationException.class);
		assertThat(admin.isEnabled()).isTrue();
		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void setUserEnabledBlocksAnotherUser() {
		User target = user(2L, "bob", "hash");
		when(userRepository.findById(2L)).thenReturn(Optional.of(target));

		UserDto result = userService.setUserEnabled(2L, false, 1L);

		assertThat(result.isEnabled()).isFalse();
		assertThat(target.isEnabled()).isFalse();
		verify(userRepository).save(target);
	}

	@Test
	void setUserEnabledFailsForMissingUser() {
		when(userRepository.findById(2L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> userService.setUserEnabled(2L, false, 1L))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void listUsersReturnsRequestedPage() {
		User alice = user(1L, "alice", "hash");
		User bob = user(2L, "bob", "hash");
		when(userRepository.findAll(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(alice, bob), PageRequest.of(0, 10), 2));

		PageResponse<UserDto> result = userService.listUsers(-5, 500);

		assertThat(result.getContent()).extracting(UserDto::getUsername).containsExactly("alice", "bob");
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(userRepository).findAll(captor.capture());
		assertThat(captor.getValue().getPageNumber()).isZero();
		assertThat(captor.getValue().getPageSize()).isEqualTo(100);
	}

	private User user(Long id, String username, String hash) {
		User user = new User();
		user.setId(id);
		user.setUsername(username);
		user.setPasswordHash(hash);
		user.setRole(Role.USER);
		user.setEnabled(true);
		return user;
	}

	private ChangePasswordRequest passwordRequest(String current, String replacement) {
		ChangePasswordRequest request = new ChangePasswordRequest();
		request.setCurrentPassword(current);
		request.setNewPassword(replacement);
		return request;
	}
}
