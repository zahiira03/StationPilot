package com.aza.stationmanagement.dto.pump;

import com.aza.stationmanagement.entities.enums.PumpStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PumpRequestDTO {

    @NotBlank(message = "Le code de la pompe est obligatoire")
    @Size(
            max = 20,
            message = "Le code ne doit pas dépasser 20 caractères"
    )
    private String code;

    @Size(
            max = 100,
            message = "Le nom ne doit pas dépasser 100 caractères"
    )
    private String name;

    @Size(
            max = 50,
            message = "Le numéro de série ne doit pas dépasser 50 caractères"
    )
    private String serialNumber;

    @Size(
            max = 50,
            message = "Le nom de l'îlot ne doit pas dépasser 50 caractères"
    )
    private String island;

    private PumpStatus pumpStatus;

    @NotNull(message = "L'identifiant de la station est obligatoire")
    private Long stationId;
}