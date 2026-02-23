package com.user_service.Mapp;

import com.user_service.DTO.UserResponseDTO;
import com.user_service.Entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Base64;

@Mapper(componentModel = "spring")
public interface UserMap {
	@Mapping(target = "role", expression = "java(user.getRole() != null ? user.getRole().getName() : null)")
	@Mapping(target = "createdByEmployeeId", expression = "java(user.getCreatedBy() != null ? user.getCreatedBy().getEmployeeId() : null)")
	@Mapping(target = "createdByRole", expression = "java(user.getCreatedBy() != null ? user.getCreatedBy().getRole().getName() : null)")
	@Mapping(target = "createdByName", expression = "java(user.getCreatedBy() != null ? user.getCreatedBy().getFirstName() + \" \" + user.getCreatedBy().getLastName() : null)")
	@Mapping(target = "hrEmployeeId", expression = "java(user.getHr() != null ? user.getHr().getEmployeeId() : null)")
	@Mapping(target = "dateOfJoining", source = "dateOfJoining")
	@Mapping(target = "profileImage", expression = "java(mapProfileImage(user.getProfileImage()))")

	UserResponseDTO toResponse(User user);

	default String mapProfileImage(byte[] image) {
		if (image == null || image.length == 0) {
			return null;
		}
		return Base64.getEncoder().encodeToString(image);
	}
}