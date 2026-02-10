package com.thrikaal.SecurityConfig;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Security filter that performs header-based authentication.
 *
 * This filter: - Reads user identity details from HTTP headers - Builds an
 * authenticated Spring Security context - Executes once per request
 *
 * Used primarily in gateway or internal microservice setups where
 * authentication is handled upstream.
 */
@Component
@Slf4j
public class HeaderAuthFilter extends OncePerRequestFilter {

	/**
	 * Intercepts every HTTP request to establish authentication using trusted
	 * headers forwarded by API Gateway or upstream services.
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		// Log incoming request for traceability and debugging
		log.info("[SUPPORT-TICKET-SERVICE] {} {}", request.getMethod(), request.getRequestURI());

		// Extract user context headers
		String email = request.getHeader("email");
		String role = request.getHeader("roles");
		String employeeId = request.getHeader("employeeId");
		String department = request.getHeader("department");

		// Authenticate only if required identity headers are present
		if (email != null && role != null && employeeId != null) {

			// Create Spring Security authority from role
			List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));

			// Build custom authenticated user object
			CurrentUser user = new CurrentUser(email, employeeId, department, role, authorities);

			// Create authentication token without credentials
			UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(user, null, authorities);

			// Set authentication into the security context
			SecurityContextHolder.getContext().setAuthentication(auth);

			// Log successful authentication details
			log.info("[SUPPORT-TICKET-SERVICE] Authenticated email={}, employeeId={}, role={}, authorities={}", email,
					employeeId, role, authorities);
		}

		// Continue the filter chain
		filterChain.doFilter(request, response);
	}
}
