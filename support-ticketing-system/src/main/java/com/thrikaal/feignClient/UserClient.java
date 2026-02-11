package com.thrikaal.feignClient;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.dto.UserResponse;




@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/users/admin/employees")
    List<UserResponse> getMyEmployees();
}
