package com.thrikaal.dto;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EmailRequestDTO {

    private String to;
    private String subject;
    private String body;
}
