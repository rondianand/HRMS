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
 * Security filter that authenticates incoming requests based on user context
 * passed through HTTP headers.
 *
 * This filter is typically used in internal service-to-service communication
 * where upstream services propagate trusted headers.
 */
@Component
@Slf4j
public class HeaderAuthFilter extends OncePerRequestFilter {

	/**
	 * Extracts authentication details from request headers and populates the Spring
	 * Security context.
	 *
	 * If required headers are missing, the request is allowed to continue without
	 * authentication.
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		// Extract user context from headers
		String email = request.getHeader("email");
		String role = request.getHeader("roles");
		String employeeId = request.getHeader("employeeId");
		String department = request.getHeader("department");

		// Authenticate only when mandatory headers are present
		if (email != null && role != null && employeeId != null) {

			var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));

			CurrentUser user = new CurrentUser(email, employeeId, department, role, authorities);

			UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(user, null, authorities);

			// Set authentication in security context for downstream usage
			SecurityContextHolder.getContext().setAuthentication(auth);

			log.info("Attendance Auth email={}, empId={}, dept={}, role={}", email, employeeId, department, role);
		}

		// Continue filter chain execution
		filterChain.doFilter(request, response);
	}
}
