package com.user_service.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component // ✅ This makes it a Spring Bean
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final JwtUtil jwtUtil;

	@SuppressWarnings("unchecked")
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String path = request.getRequestURI();

		if (path.contains("/login") || path.contains("/refresh")) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = null;
		if (request.getCookies() != null) {
			for (Cookie cookie : request.getCookies()) {
				if ("ACCESS_TOKEN".equals(cookie.getName())) {
					token = cookie.getValue();
				}
			}
		}

		if (token == null) {
			log.warn("ACCESS_TOKEN missing");
			filterChain.doFilter(request, response);
			return;
		}

		try {
			Claims claims = jwtUtil.validateToken(token);
			String email = claims.getSubject();
			String employeeId = claims.get("employeeId", String.class);
			List<String> roles = claims.get("roles", List.class);

			var authorities = roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role))
					.collect(Collectors.toList());

			var auth = new UsernamePasswordAuthenticationToken(email, null, authorities);

			// ✅ store employeeId safely
			auth.setDetails(employeeId);

			SecurityContextHolder.getContext().setAuthentication(auth);

			log.info("Authenticated email={} with roles={}, employeeId={}", email, roles, employeeId);

		} catch (Exception e) {
			log.error("JWT validation failed: {}", e.getMessage());
			SecurityContextHolder.clearContext();
		}

		filterChain.doFilter(request, response);
	}
}

//