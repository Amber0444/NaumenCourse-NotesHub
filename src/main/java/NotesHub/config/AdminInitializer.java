package NotesHub.config;

import NotesHub.entity.Role;
import NotesHub.entity.User;
import NotesHub.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "noteshub.seed-admin", name = "enabled", havingValue = "true")
@Slf4j
public class AdminInitializer implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String username;
	private final String password;

	public AdminInitializer(UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${noteshub.seed-admin.username:admin}") String username,
			@Value("${noteshub.seed-admin.password:admin12345}") String password) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.username = username;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		String normalizedUsername = username.trim();
		if (userRepository.existsByUsername(normalizedUsername)) {
			log.info("Администратор «{}» уже существует — создание пропущено", normalizedUsername);
			return;
		}
		User admin = new User();
		admin.setUsername(normalizedUsername);
		admin.setPasswordHash(passwordEncoder.encode(password));
		admin.setRole(Role.ADMIN);
		admin.setEnabled(true);
		userRepository.save(admin);
		log.warn("Создан администратор по умолчанию «{}». Смените пароль в рабочем окружении!",
				normalizedUsername);
	}
}
