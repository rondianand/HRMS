package com.examployee_hub.securityconfig;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUser {
	private String email;
	private String employeeId;
	private String department;
	private String role;
	private Collection<? extends GrantedAuthority> authorities;

	public static CurrentUser getCurrentUser() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof CurrentUser cu) {
			return cu;
		}
		throw new RuntimeException("No authenticated user found in context");
	}
}