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
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
public class HeaderAuthFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		log.info("[support-ticket-SERVICE] {} {}", request.getMethod(), request.getRequestURI());

		String email = request.getHeader("email");
		String rolesHeader = request.getHeader("roles");
		String employeeId = request.getHeader("employeeId");

		if (email != null && rolesHeader != null && employeeId != null) {

			List<SimpleGrantedAuthority> authorities = Arrays.stream(rolesHeader.split(","))
					.map(r -> new SimpleGrantedAuthority("ROLE_" + r)).collect(Collectors.toList());

			CurrentUser currentUser = new CurrentUser(email, employeeId, authorities);

			UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(currentUser, null,
					authorities);

			SecurityContextHolder.getContext().setAuthentication(auth);

			log.info("[ATTENDANCE-SERVICE] Authenticated email={}, employeeId={}, roles={}", email, employeeId,
					rolesHeader);
		}

		filterChain.doFilter(request, response);
	}
}
