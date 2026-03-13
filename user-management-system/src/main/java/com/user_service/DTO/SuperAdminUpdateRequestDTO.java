package com.user_service.DTO;

import lombok.Data;

@Data
public class SuperAdminUpdateRequestDTO {

    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String department;
    private String address;

}