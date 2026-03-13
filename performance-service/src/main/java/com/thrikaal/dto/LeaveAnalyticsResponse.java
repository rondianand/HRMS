package com.thrikaal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LeaveAnalyticsResponse {

	private long workingDays;
    private long leavesTaken;

    private double leavePercentage;
    private double workingPercentage;
}
