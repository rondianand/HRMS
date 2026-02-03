package com.user_service.config;

import com.user_service.Entity.User;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@SuppressWarnings("serial")
@Getter
@Slf4j
public class CustomUserDetails implements UserDetails {

	private final User user;

	public CustomUserDetails(User user) {
		this.user = user;
		log.debug("CustomUserDetails initialized for email={}", user.getEmail());
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		List<SimpleGrantedAuthority> authorities = List
				.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName()));

		log.debug("Authorities for email={}: {}", user.getEmail(), authorities);
		return authorities;
	}

	@Override
	public String getPassword() {
		return user.getPassword();
	}

	/**
	 * 🔐 IMPORTANT: Spring Security username = EMAIL
	 */
	@Override
	public String getUsername() {
		return user.getEmail(); // ✅ EMAIL
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return true;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return true;
	}
}
