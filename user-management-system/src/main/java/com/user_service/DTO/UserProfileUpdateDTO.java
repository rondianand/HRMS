package com.user_service.DTO;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class UserProfileUpdateDTO {

	private String firstName;
	private String lastName;

	private String phoneNumber;

	private MultipartFile profileImage;
	private String address;
}
