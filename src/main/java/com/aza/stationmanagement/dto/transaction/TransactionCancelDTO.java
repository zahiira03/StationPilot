package com.aza.stationmanagement.dto.transaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionCancelDTO {

    @NotBlank(message = "Cancellation reason is required")
    @Size(
            max = 255,
            message = "Cancellation reason must not exceed 255 characters"
    )
    private String reason;
}