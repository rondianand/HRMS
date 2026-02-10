package com.attendance_service.userclient;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.attendance_service.DTOs.UserResponse;


@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/users/admin/employees")
    List<UserResponse> getMyEmployees();
}
