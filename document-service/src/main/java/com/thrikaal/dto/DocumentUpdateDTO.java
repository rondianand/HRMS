package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentUpdateDTO {

    private DocumentType documentType;
}
