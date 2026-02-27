package com.thrikaal.controller;

import com.thrikaal.dto.AddReviewDto;
import com.thrikaal.dto.ReviewResponseDTO;
import com.thrikaal.service.ReviewService;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.service.ProjectService;

import lombok.RequiredArgsConstructor;

/**
 * REST Controller responsible for managing Project Review operations.
 *
 * Functional Responsibilities: - Create a review for a specific project -
 * Retrieve all reviews - Retrieve reviews submitted by the currently
 * authenticated user
 *
 * Business Context: Reviews are typically associated with projects and are used
 * for feedback, evaluation, or performance tracking purposes.
 *
 * Base URL: /api/reviews
 */
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

	private final ReviewService reviewService;

	/**
	 * Creates a new review for a given project.
	 *
	 * Business Flow: - Accepts review payload - Associates review with provided
	 * projectCode - Delegates creation logic to service layer
	 *
	 * @param projectCode  Unique project identifier
	 * @param addReviewDto Review creation payload
	 * @return Created ReviewResponseDTO
	 */
	@PostMapping("/create/{projectCode}")
	public ResponseEntity<ReviewResponseDTO> addReview(@PathVariable String projectCode,
			@RequestBody AddReviewDto addReviewDto) {
		return ResponseEntity.ok(reviewService.createReview(projectCode, addReviewDto));
	}

	/**
	 * Retrieves all reviews available in the system.
	 *
	 * Typically used for administrative or reporting purposes.
	 *
	 * @return List of ReviewResponseDTO
	 */
	@GetMapping("/getAll-reviews")
	public ResponseEntity<List<ReviewResponseDTO>> getAllReviews() {
		return ResponseEntity.ok(reviewService.getAllReviews());

	}

	/**
	 * Retrieves reviews submitted by the currently authenticated user.
	 *
	 * Business Rule: - Only returns reviews belonging to the requesting user.
	 *
	 * @return List of ReviewResponseDTO
	 */
	@GetMapping("/getMy-reviews")
	public ResponseEntity<List<ReviewResponseDTO>> getMyReviews() {
		return ResponseEntity.ok(reviewService.getMyReviews());

	}

}
