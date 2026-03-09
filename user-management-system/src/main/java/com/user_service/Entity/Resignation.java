package com.user_service.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "resignation_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Resignation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeId;

    private LocalDate resignationDate;

    private LocalDate lastWorkingDate;

    private String noticePeriod;

    private String reason;

    @Column(length = 2000)
    private String detailedReason;

    private String contactEmail;

    private String contactPhone;

    private String fileName;

    private String fileType;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] document;

    private String status; // PENDING / APPROVED / REJECTED

    private String approvedBy;
    private String approvedByName;
    private String approvedByEmail;

    private LocalDateTime approvedAt;

    private LocalDateTime createdAt;
}