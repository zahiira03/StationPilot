package com.aza.stationmanagement.dto.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class SaleCheckoutDTO {

    @NotEmpty
    @Size(max = 3)
    private List<@Valid SalePaymentRequestDTO> payments;
}
