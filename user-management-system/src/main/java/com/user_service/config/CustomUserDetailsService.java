package com.user_service.config;

import com.user_service.Entity.User;
import com.user_service.Repo.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	/**
	 * Spring Security calls this with: authenticationManager.authenticate(new
	 * UsernamePasswordAuthenticationToken(email, password))
	 */
	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

		log.debug("Loading user by email={}", email);

		User user = userRepository.findByEmail(email).orElseThrow(() -> {
			log.warn("User not found with email={}", email);
			return new UsernameNotFoundException("User not found with email: " + email);
		});

		log.debug("User loaded successfully | email={} | role={}", user.getEmail(), user.getRole().getName());

		return new CustomUserDetails(user);
	}
}
