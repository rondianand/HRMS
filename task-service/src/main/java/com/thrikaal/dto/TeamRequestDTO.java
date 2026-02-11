package com.thrikaal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class TeamRequestDTO {

    @NotBlank
    private String name;

    @NotNull
    @Size(min = 1, message = "At least one employeeId is required")
    private Set<@NotBlank String> employeeIds;
}
