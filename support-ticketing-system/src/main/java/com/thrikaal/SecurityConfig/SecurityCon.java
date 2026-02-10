package com.thrikaal.SecurityConfig;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security configuration for ticket-related APIs.
 *
 * Defines authentication requirements and integrates custom header-based
 * authentication into the filter chain.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityCon {

	/** Custom filter that authenticates requests using HTTP headers */
	private final HeaderAuthFilter headerAuthFilter;

	/**
	 * Configures the security filter chain.
	 *
	 * - Disables CSRF (stateless, header-based authentication) - Secures
	 * /tickets/** endpoints - Allows public access to all other endpoints -
	 * Registers HeaderAuthFilter before default auth filters
	 */
	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

		http
				// Disable CSRF protection as authentication is handled via trusted headers
				.csrf(csrf -> csrf.disable())

				// Define authorization rules
				.authorizeHttpRequests(auth -> auth
						// Ticket APIs require authenticated users
						.requestMatchers("/tickets/**").authenticated()
						// All other APIs are publicly accessible
						.anyRequest().permitAll())

				// Add custom header-based authentication filter
				.addFilterBefore(headerAuthFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}
