package com.thrikaal.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationUserStatusDTO {

    private String employeeId;
    private boolean readStatus;
}
