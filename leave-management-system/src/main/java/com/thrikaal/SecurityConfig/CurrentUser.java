package com.thrikaal.SecurityConfig;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

@Getter
@AllArgsConstructor
public class CurrentUser {
	private String email;
	private String employeeId;
	private Collection<? extends GrantedAuthority> authorities;
}
