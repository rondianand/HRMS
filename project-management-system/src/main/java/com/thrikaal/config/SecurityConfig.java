package com.thrikaal.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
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
@EnableMethodSecurity
public class SecurityConfig {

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
	SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

		http.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(
						auth -> auth.requestMatchers("/tickets/**").authenticated().anyRequest().permitAll())
				.addFilterBefore(headerAuthFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}