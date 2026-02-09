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

@Component
@Slf4j
public class HeaderAuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        log.info("[SUPPORT-TICKET-SERVICE] {} {}", request.getMethod(), request.getRequestURI());

        String email = request.getHeader("email");
        String role = request.getHeader("roles");
        String employeeId = request.getHeader("employeeId");
        String department = request.getHeader("department");

        if (email != null && role != null && employeeId != null) {

            List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));

            CurrentUser user = new CurrentUser(email, employeeId, department, role, authorities);

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(user, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(auth);

            log.info("[SUPPORT-TICKET-SERVICE] Authenticated email={}, employeeId={}, role={}, authorities={}",
                    email, employeeId, role, authorities);
        }

        filterChain.doFilter(request, response);
    }
}
