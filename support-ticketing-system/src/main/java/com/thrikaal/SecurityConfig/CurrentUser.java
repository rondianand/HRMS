//package com.thrikaal.SecurityConfig;
//
//import lombok.AllArgsConstructor;
//import lombok.Getter;
//import org.springframework.security.core.GrantedAuthority;
//
//import java.util.Collection;
//
//@Getter
//@AllArgsConstructor
//public class CurrentUser {
//	private String email;
//	private String employeeId;
//	private Collection<? extends GrantedAuthority> authorities;
//}

package com.thrikaal.SecurityConfig;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public class CurrentUser {

    private String email;
    private String employeeId;
    private String department;
    private String role; // ✅ Added role field
    private Collection<? extends GrantedAuthority> authorities;

    public CurrentUser(String email, String employeeId, String department, String role,
                       Collection<? extends GrantedAuthority> authorities) {
        this.email = email;
        this.employeeId = employeeId;
        this.department = department;
        this.role = role;
        this.authorities = authorities;
    }

    public String getEmail() {
        return email;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public String getDepartment() {
        return department;
    }

    public String getRole() {
        return role; // ✅ getter for role
    }

    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    // ✅ Utility to get currently logged-in user
    public static CurrentUser getCurrentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof CurrentUser cu) {
            return cu;
        }
        throw new RuntimeException("No authenticated user found in context");
    }
}

