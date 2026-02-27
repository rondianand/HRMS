package com.thrikaal.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.PerformanceDashboardDTO;
import com.thrikaal.service.impl.PerformanceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller responsible for handling Employee Performance Dashboard
 * operations.
 *
 * Functional Responsibilities: - Fetch aggregated performance metrics - Provide
 * dashboard-level insights for the authenticated employee
 *
 * Business Context: The performance dashboard typically includes: - Task
 * performance metrics - Project contributions - Review summaries - Productivity
 * indicators
 *
 * Security: - Requires authenticated user - Dashboard data is returned based on
 * the requesting employee context
 *
 * Base URL: /api/performance
 */
@RestController
@RequestMapping("/api/performance")
@RequiredArgsConstructor
@Slf4j
public class PerformanceController {

	private final PerformanceService service;

	/**
	 * Retrieves the complete performance dashboard for the authenticated user.
	 *
	 * Business Flow: - Validates authentication - Delegates aggregation logic to
	 * PerformanceService - Returns consolidated dashboard response
	 *
	 * @param user Authenticated user
	 * @return PerformanceDashboardDTO containing summarized metrics
	 */
	@GetMapping("/dashboard")
	public ResponseEntity<PerformanceDashboardDTO> getDashboard(@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);
		return ResponseEntity.ok(service.getFullDashboard(user));
	}

	/**
	 * Validates authentication of the current user.
	 *
	 * @param user Current authenticated user
	 * @throws RuntimeException if authentication details are missing
	 */
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new RuntimeException("Authentication required");
		}
	}
}