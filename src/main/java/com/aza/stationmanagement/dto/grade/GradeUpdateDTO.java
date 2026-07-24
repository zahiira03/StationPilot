package com.aza.stationmanagement.dto.grade;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GradeUpdateDTO {

    @NotBlank(message = "Grade code is required")
    @Size(max = 50, message = "Grade code must not exceed 50 characters")
    private String code;

    @NotBlank(message = "Grade name is required")
    @Size(max = 100, message = "Grade name must not exceed 100 characters")
    private String name;



}