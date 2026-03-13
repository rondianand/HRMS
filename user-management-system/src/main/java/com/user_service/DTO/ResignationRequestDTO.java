package com.user_service.DTO;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ResignationRequestDTO {

    private LocalDate resignationDate;

    private LocalDate lastWorkingDate;

    private String noticePeriod;

    private String reason;

    private String detailedReason;

    private String contactEmail;

    private String contactPhone;
}