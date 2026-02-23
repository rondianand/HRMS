package com.thrikaal.SecurityConfig;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Central Spring Security configuration for the application.
 *
 * Configures request authorization rules and integrates custom authentication
 * filters into the security filter chain.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

	/** Custom filter that authenticates requests using HTTP headers */
	private final HeaderAuthFilter headerAuthFilter;

	/**
	 * Defines the security filter chain and access rules.
	 *
	 * @param http HttpSecurity configuration
	 * @return configured SecurityFilterChain
	 * @throws Exception in case of configuration errors
	 */
	@Bean
	private SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

		http.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(
						auth -> auth.requestMatchers("/leave-requests/**").authenticated().anyRequest().permitAll())
				.addFilterBefore(headerAuthFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}