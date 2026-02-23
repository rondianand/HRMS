package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DocumentUpdateRequestDTO {

	@NotNull
	private String employeeId;
	private DocumentType documentType;
}