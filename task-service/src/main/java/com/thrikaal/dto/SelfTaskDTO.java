package com.thrikaal.dto;


import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SelfTaskDTO {
	
	@NotBlank
    private String title;
    private String description;
  
}
