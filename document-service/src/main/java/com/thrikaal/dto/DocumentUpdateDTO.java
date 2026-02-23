package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DocumentUpdateDTO {
	private DocumentType documentType;
}