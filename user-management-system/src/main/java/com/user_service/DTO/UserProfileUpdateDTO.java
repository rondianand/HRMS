package com.user_service.DTO;

import lombok.*;
import org.springframework.web.multipart.MultipartFile;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileUpdateDTO {
	private String firstName;
	private String lastName;

	private String phoneNumber;

	private MultipartFile profileImage;
	private String address;
}