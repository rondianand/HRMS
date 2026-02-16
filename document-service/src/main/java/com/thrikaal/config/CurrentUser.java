package com.thrikaal.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUser {

	private String email;
	private String employeeId;
	private Collection<? extends GrantedAuthority> authorities;

	public static CurrentUser getCurrentUser() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof CurrentUser user) {
			return user;
		}
		throw new RuntimeException("No authenticated user found");
	}
}
