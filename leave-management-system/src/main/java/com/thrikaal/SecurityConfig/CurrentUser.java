package com.thrikaal.SecurityConfig;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the authenticated user details stored in the Spring Security
 * context.
 *
 * This object is populated during authentication and can be accessed throughout
 * the application to retrieve user identity and authorization data.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUser {

	/** Email address of the authenticated user */
	private String email;

	/** Unique employee identifier */
	private String employeeId;

	/** Department to which the user belongs */
	private String department;

	/** Role assigned to the user (e.g., USER, ADMIN) */
	private String role;

	/** Granted authorities used by Spring Security for authorization */
	private Collection<? extends GrantedAuthority> authorities;

	/**
	 * Retrieves the currently authenticated user from the security context.
	 *
	 * @return CurrentUser of the logged-in user
	 * @throws RuntimeException if no authenticated user is found
	 */
	public static CurrentUser getCurrentUser() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

		if (principal instanceof CurrentUser cu) {
			return cu;
		}
		throw new RuntimeException("No authenticated user found in context");
	}
}
