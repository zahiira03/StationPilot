package com.aza.stationmanagement.repository.projection;

import java.math.BigDecimal;

public interface HourlySalesProjection {
    Integer getHour();
    BigDecimal getFuelAmount();
    BigDecimal getShopAmount();
}
