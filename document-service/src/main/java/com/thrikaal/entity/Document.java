package com.thrikaal.entity;

import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
@Entity
@Table(
        name = "documents",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"employee_id", "document_type"}
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // from user-service
    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false,length = 50)
    private DocumentType documentType;

    @Enumerated(EnumType.STRING)
    private DocumentStatus status;

    // populated only when uploaded
    private String fileName;

    private String fileType;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] fileData;

    private Long fileSize;

    private String createdBy;

    private LocalDateTime uploadedAt;
}
