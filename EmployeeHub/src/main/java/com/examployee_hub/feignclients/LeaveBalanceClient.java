package com.examployee_hub.feignclients;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.examployee_hub.DTO.LeaveBalanceDTO;

@FeignClient(name = "leave-management-system")
public interface LeaveBalanceClient {

    @GetMapping("/leave-requests/leave-balance")
    List<LeaveBalanceDTO> getAllLeaveBalances();
}
