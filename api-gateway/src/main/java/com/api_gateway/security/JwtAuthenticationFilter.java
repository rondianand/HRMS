package com.api_gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter implements WebFilter {

	private final JwtUtil jwtUtil;

	@SuppressWarnings("unchecked")
	@Override
	public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {

		if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
			return chain.filter(exchange);
		}

		String path = normalizePath(exchange.getRequest().getURI().getPath());
		HttpMethod method = exchange.getRequest().getMethod();

		log.info("[API-GATEWAY] Incoming request: {} {}", method, path);

		/** 1️) Skip public endpoints */
		if (path.equals("/api/users/login") || path.equals("/api/users/refresh") || path.equals("/api/audit-log/log")) {
			return chain.filter(exchange);
		}

		/** 2️) Read JWT from cookie */
		HttpCookie cookie = exchange.getRequest().getCookies().getFirst("ACCESS_TOKEN");
		String token = cookie != null ? cookie.getValue() : null;

		/** 3️) Fallback to Authorization header */
		if (token == null) {
			String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
			if (authHeader != null && authHeader.startsWith("Bearer ")) {
				token = authHeader.substring(7);
			}
		}

		/** 4️) Reject if no token */
		if (token == null) {
			log.warn("[API-GATEWAY] Missing token for {} {}", method, path);
			exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
			return exchange.getResponse().setComplete();
		}

		try {
			/** 5️) Validate JWT */
			Claims claims = jwtUtil.validateToken(token);
			String email = claims.getSubject();
			List<String> roles = claims.get("roles", List.class);

			if (roles == null || roles.isEmpty()) {
				log.warn("[API-GATEWAY] Roles missing in token for email={}", email);
				exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
				return exchange.getResponse().setComplete();
			}

			log.info("[API-GATEWAY] Authenticated email={}, roles={}, method={}", email, roles, method);
			;

			/** 6️) Role-based API authorization */
			if (!isAuthorized(path, roles)) {
				log.warn("[API-GATEWAY] FORBIDDEN: path={}, roles={}", path, roles);
				exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
				return exchange.getResponse().setComplete();
			}
			// Forward headers including employeeId directly
			String employeeId = claims.get("employeeId", String.class);
			String department = claims.get("department", String.class);

			/** 7️) Forward headers to downstream services */
			exchange = exchange.mutate()
					.request(exchange.getRequest().mutate().header("email", email)
							.header("roles", String.join(",", roles)).header("employeeId", employeeId)
							.header("department", department).build())
					.build();

			/** 8️) Set Spring Security context */
			var authorities = roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role))
					.collect(Collectors.toList());
			var authentication = new UsernamePasswordAuthenticationToken(email, null, authorities);

			return chain.filter(exchange)
					.contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));

		} catch (JwtException ex) {
			log.error("[API-GATEWAY] JWT validation failed: {}", ex.getMessage());
			exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
			return exchange.getResponse().setComplete();
		}
	}

	// Normalize path (remove trailing slash)
	private String normalizePath(String path) {
		if (path.endsWith("/") && path.length() > 1) {
			return path.substring(0, path.length() - 1);
		}
		return path;
	}

	// Role vs API path
	private boolean isAuthorized(String path, List<String> roles) {

		// ADMIN or HR can register users
		if (path.equals("/api/users/register")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN"));
		}

		if (path.equals("/api/users/by-department") || path.equals("/api/users/by-employee")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN"));
		}

		if (path.startsWith("/api/admin/"))
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN"));
		if (path.startsWith("/api/hr/"))
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("HR"));

		// SUPER_ADMIN endpoints
		if (path.startsWith("/api/users/super_admin/") || path.startsWith("/api/users/admins")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("SUPER_ADMIN")||r.equalsIgnoreCase("ADMIN"));
		}
		if (path.startsWith("/api/employee_attend/")) {
		    return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN") ||
		    		r.equalsIgnoreCase("SUPER_ADMIN")||r.equalsIgnoreCase("PROJECT_MANAGER"));
		}
		
		
		if (path.startsWith("/leave-requests/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN")
					|| r.equalsIgnoreCase("SUPER_ADMIN")||r.equalsIgnoreCase("PROJECT_MANAGER"));
		}
		if (path.startsWith("/api/employee-hub/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN"));
		}

		if (path.startsWith("/api/audit-log/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN")
					|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/tickets/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") 
					|| r.equalsIgnoreCase("PROJECT_MANAGER")|| r.equalsIgnoreCase("ADMIN"));
		}

		// NOTIFICATIONS PATH MATCHING
		if (path.startsWith("/api/notifications/getMyNotifications") || path.startsWith("/api/notifications/service")
				|| path.startsWith("/api/notifications/service/team")
				|| path.startsWith("/api/notifications/markAllRead")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN")
					|| r.equalsIgnoreCase("SUPER_ADMIN")|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/api/notifications/create") || path.startsWith("/api/notifications/users")
				|| path.startsWith("/api/notifications/update") || path.startsWith("/api/notifications/delete")
				|| path.startsWith("/api/notifications/getAll") || path.startsWith("/api/notifications/get")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN") || r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		// TASKS PATH MATCHING
		if (path.startsWith("/api/tasks/selftasks") || path.startsWith("/api/tasks/self")
				|| path.startsWith("/api/tasks/mytasks") || path.startsWith("/api/tasks/reviews")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE"));
		}

		// NOTIFICATIONS PATH MATCHING
		
		if (path.startsWith("/api/performance/create") || path.startsWith("/api/performance/reviews")
				|| path.startsWith("/api/performance/my") || path.startsWith("/api/performance/percentage")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN")
					|| r.equalsIgnoreCase("SUPER_ADMIN") ||r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/api/tasks/update/") || path.startsWith("/api/tasks/getAll/")
				|| path.startsWith("/api/tasks/delete/") || path.startsWith("/api/tasks/allReviews/")
				|| path.startsWith("/api/tasks/task/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/api/tasks/top-performers") || path.startsWith("/api/tasks/low-performers")
				|| path.startsWith("/api/tasks/summary") || path.startsWith("/api/performance/department-wise")
				|| path.startsWith("/api/performance/employees") || path.startsWith("/api/performance/dashboard")
				|| path.startsWith("/api/tasks/review") || path.startsWith("/api/tasks/create")
				|| path.startsWith("/api/performance/percentage")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN")|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/api/tasks/status") || path.startsWith("/api/tasks/get")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("PROJECT_MANAGER")|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		// DOCUMENTS PATH MATCHING
		if (path.startsWith("/api/documents/download") || path.startsWith("/api/documents/my")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE")|| r.equalsIgnoreCase("ADMIN"));
		}

		if (path.startsWith("/api/documents/upload") || path.startsWith("/api/documents/")
				|| path.startsWith("/api/documents/status/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN")|| r.equalsIgnoreCase("SUPER_ADMIN"));
		}

		// EVENTS PATH MATCHING
		if (path.startsWith("/api/events/getAllEvents")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE"));
		}

		if (path.startsWith("/api/events/create") || path.startsWith("/api/events/getAll")
				|| path.startsWith("/api/events/update") || path.startsWith("/api/events/getEvent")
				|| path.startsWith("/api/events/deleteEvent")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN") || r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		// TEAMS Path matching
		if (path.startsWith("/api/teams/myteams")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE"));
		}

		if (path.startsWith("/api/teams/create") || path.startsWith("/api/teams/update")
				|| path.startsWith("/api/teams/get") || path.startsWith("/api/teams/delete")
				|| path.startsWith("/api/teams/getTeams")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN"));
		}

		// Project-service Path Matching
		if (path.startsWith("/api/projects/myProjects") || path.startsWith("/api/reviews/getMy-reviews")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN")|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		if (path.startsWith("/api/reviews/create") || path.startsWith("/api/reviews/getAll-reviews")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("SUPER_ADMIN"));
		}

		// FRIDAY(06-03-2025)-ANAND employee
		if (path.startsWith("/api/resignations/apply") || path.startsWith("/api/resignations/my-get")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("EMPLOYEE") || r.equalsIgnoreCase("ADMIN")
					|| r.equalsIgnoreCase("PROJECT_MANAGER"));
		}

		// FRIDAY-ANAND FOR ADMIN
		if (path.startsWith("/api/resignations/admin/")) {
			return roles.stream().anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("SUPER_ADMIN"));
		}
		return true;
	}
}