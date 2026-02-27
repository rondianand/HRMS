package com.thrikaal.service;

import com.thrikaal.dto.AddReviewDto;
import com.thrikaal.dto.ReviewResponseDTO;

import java.util.List;

public interface ReviewService {
	ReviewResponseDTO createReview(String projectCode, AddReviewDto addReviewDto);

	List<ReviewResponseDTO> getAllReviews();

	List<ReviewResponseDTO> getMyReviews();
}