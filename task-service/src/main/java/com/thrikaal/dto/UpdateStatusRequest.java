package com.thrikaal.dto;

import com.thrikaal.enums.TaskStatus;

import lombok.Data;

@Data
public class UpdateStatusRequest {
    private TaskStatus status;
}