package com.user_service.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.List;

@Component
@Slf4j
public class JwtUtil {

	private static final String SECRET_KEY = "my-super-secret-key-which-is-at-least-32-bytes-long";

	private static final long ACCESS_EXP = 1000 * 60 * 15; // 15 min
	private static final long REFRESH_EXP = 1000 * 60 * 60 * 24 * 7; // 7 days

	private final Key key = Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));

	// ===========================
	// GENERATE ACCESS TOKEN (EMAIL)
	// ===========================
	public String generateAccessToken(String email, List<String> roles, String department, String employeeId) {

		String token = Jwts.builder().setSubject(email) // ✅ EMAIL AS SUBJECT
				.claim("roles", roles) // ✅ Roles
				.claim("employeeId", employeeId) // ✅ Employee ID
				.claim("department", department).setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + ACCESS_EXP))
				.signWith(key, SignatureAlgorithm.HS256).compact();

		log.info("Generated ACCESS token for email={} with employeeId={}", email, employeeId);
		return token;
	}

	// ===========================
	// GENERATE REFRESH TOKEN
	// ===========================
	public String generateRefreshToken(String email) {

		String token = Jwts.builder().setSubject(email) // ✅ EMAIL
				.setIssuedAt(new Date()).setExpiration(new Date(System.currentTimeMillis() + REFRESH_EXP))
				.signWith(key, SignatureAlgorithm.HS256).compact();

		log.info("Generated REFRESH token for email={}", email);
		return token;
	}

	// ===========================
	// VALIDATE TOKEN
	// ===========================
	public Claims validateToken(String token) {
		return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
	}

	// ===========================
	// EXTRACT EMAIL
	// ===========================
	public String extractEmail(String token) {
		try {
			String email = validateToken(token).getSubject();
			log.debug("Extracted email={} from token", email);
			return email;
		} catch (JwtException e) {
			log.error("Failed to extract email: {}", e.getMessage());
			throw e;
		}
	}

	// ===========================
	// EXTRACT ROLES
	// ===========================
	@SuppressWarnings("unchecked")
	public List<String> extractRoles(String token) {
		try {
			return (List<String>) validateToken(token).get("roles");
		} catch (JwtException e) {
			log.error("Failed to extract roles: {}", e.getMessage());
			throw e;
		}
	}

	// ===========================
	// CHECK EXPIRATION
	// ===========================
	public boolean isTokenExpired(String token) {
		try {
			return validateToken(token).getExpiration().before(new Date());
		} catch (JwtException e) {
			return true;
		}
	}
}
