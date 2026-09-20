package com.aza.stationmanagement.repository.projection;

import java.math.BigDecimal;

public interface FuelSalesBreakdownProjection {
    String getLabel();
    BigDecimal getAmount();
}
