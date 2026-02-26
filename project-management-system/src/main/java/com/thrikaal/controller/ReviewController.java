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

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/create/{projectCode}")
    public ResponseEntity<ReviewResponseDTO> addReview(@PathVariable String projectCode, @RequestBody AddReviewDto addReviewDto){
        return ResponseEntity.ok(reviewService.createReview(projectCode,addReviewDto));
    }
    
    
    @GetMapping("/getAll-reviews")
    public ResponseEntity<List<ReviewResponseDTO>> getAllReviews(){
    	return ResponseEntity.ok(reviewService.getAllReviews());
    			
    }

    @GetMapping("/getMy-reviews")
    public ResponseEntity<List<ReviewResponseDTO>> getMyReviews(){
        return ResponseEntity.ok(reviewService.getMyReviews());

    }


}
