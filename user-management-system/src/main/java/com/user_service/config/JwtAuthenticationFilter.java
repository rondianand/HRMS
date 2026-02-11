package com.user_service.config;
 
import io.jsonwebtoken.Claims;

import jakarta.servlet.FilterChain;

import jakarta.servlet.ServletException;

import jakarta.servlet.http.Cookie;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;
 
import java.io.IOException;

import java.util.List;

import java.util.stream.Collectors;
 
@Component

@RequiredArgsConstructor

@Slf4j

public class JwtAuthenticationFilter extends OncePerRequestFilter {
 
    private final JwtUtil jwtUtil;
 
    @SuppressWarnings("unchecked")

    @Override

    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)

            throws ServletException, IOException {
 
        String path = request.getRequestURI();
 
        // 1️⃣ Skip public endpoints

        if (path.contains("/login") || path.contains("/refresh") ) {

            filterChain.doFilter(request, response);

            return;

        }
        
        if (path.startsWith("/internal/users/")) {
            String roles = request.getHeader("roles");
            String employeeId = request.getHeader("employeeId");

            if (employeeId == null || roles == null) {
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                return;
            }
        }

 
        String email = null;

        String employeeId = null;

        List<String> roles = null;
 
        // 2️⃣ Try cookie first

        if (request.getCookies() != null) {

            for (Cookie cookie : request.getCookies()) {

                if ("ACCESS_TOKEN".equals(cookie.getName())) {

                    String token = cookie.getValue();

                    try {

                        Claims claims = jwtUtil.validateToken(token);

                        email = claims.getSubject();

                        employeeId = claims.get("employeeId", String.class);

                        roles = claims.get("roles", List.class);

                        break; // token found

                    } catch (Exception e) {

                        log.warn("[JWT FILTER] Invalid ACCESS_TOKEN: {}", e.getMessage());

                    }

                }

            }

        }
 
        // 3️⃣ Fallback to headers (API Gateway)

        if (email == null && request.getHeader("email") != null && request.getHeader("roles") != null) {

            email = request.getHeader("email");

            employeeId = request.getHeader("employeeId");

            roles = List.of(request.getHeader("roles").split(","));

        }
 
        // 4️⃣ If no auth info, reject request

        if (email == null || roles == null) {

            log.warn("[JWT FILTER] Missing authentication for path={}", path);

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            return;

        }
 
        // 5️⃣ Set SecurityContext for @PreAuthorize

        var authorities = roles.stream()

                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))

                .collect(Collectors.toList());
 
        var auth = new UsernamePasswordAuthenticationToken(email, null, authorities);

        auth.setDetails(employeeId);

        SecurityContextHolder.getContext().setAuthentication(auth);
 
        log.info("[JWT FILTER] Authenticated email={}, roles={}, employeeId={}", email, roles, employeeId);
 
        filterChain.doFilter(request, response);

    }

}
 
 
 
 
 