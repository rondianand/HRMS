package com.thrikaal.dto;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProjectAnalyticsResponse {
 
    private long completed;
    private long inProgress;
    private long assigned;
    private long planning;
    private long newStatus;
    private long deadline;
     
    private double planningPercentage;
    private double newPercentage;
    private double deadlinePercentage;
 
    private double completedPercentage;
    private double inProgressPercentage;
    private double assignedPercentage;
}