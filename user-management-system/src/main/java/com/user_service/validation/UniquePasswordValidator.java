package com.user_service.validation; // <-- lowercase

import com.user_service.Repo.UserRepository;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UniquePasswordValidator implements ConstraintValidator<UniquePassword, String> {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	@Override
	public boolean isValid(String password, ConstraintValidatorContext context) {
		if (password == null)
			return false;

		return userRepository.findAll().stream()
				.noneMatch(user -> passwordEncoder.matches(password, user.getPassword()));
	}
}
