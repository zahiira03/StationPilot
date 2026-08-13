# Security matrix and Tank integration contract

## Authorization matrix

All authenticated users are restricted to the `stationId` carried by their validated JWT.
Role checks at controller level are complemented by station checks in the service layer.

| Resource | Read | Create/update/delete |
|---|---|---|
| Station | ADMIN (stations they created); OPERATOR/CASHIER (own station by ID) | ADMIN (stations they created) |
| Pump | ADMIN, OPERATOR, CASHIER (own station) | ADMIN; status: ADMIN or OPERATOR |
| Nozzle | ADMIN, OPERATOR, CASHIER (own station) | ADMIN; status: ADMIN or OPERATOR |
| Grade | ADMIN, OPERATOR, CASHIER (own station) | ADMIN (own station) |
| AppUser | ADMIN (own station) | ADMIN (own station) |

Only an administrator can create a station. The creator is stored in `stations.created_by_user_id`,
and the administrator's list is filtered to stations created by that user.

## Grade uniqueness decision

A grade belongs to a station only through `Grade -> Tank -> Station`; there is no direct
`Grade -> Station` relation. Service queries therefore use the Tank relationship. The current
database constraint still makes `grades.code` globally unique; changing it to station-scoped
uniqueness would require a different relational design because PostgreSQL cannot create a simple
cross-table unique constraint through `tanks.station_id`.

## Tank ownership boundary

The Tank collaborator owns the Tank aggregate and its business rules. Other modules must not write
`Tank.currentStock` directly. Stock changes go through a dedicated application contract.

```java
public interface TankStockService {
    TankResponseDto withdraw(Long tankId, BigDecimal volume);
    TankResponseDto receive(Long tankId, BigDecimal volume);
    TankResponseDto recordMeasure(Long tankId, BigDecimal measuredStock);
    boolean hasAvailableStock(Long tankId, BigDecimal requestedVolume);
}
```

Required invariants:

- the authenticated user and tank belong to the same station;
- volume is strictly positive;
- stock never becomes negative or exceeds capacity;
- each stock mutation is transactional and concurrency-safe;
- completing the same transaction twice never withdraws stock twice;
- threshold crossings create or update the appropriate alert;
- every mutation records a traceable stock movement.

## Integration flows

Transaction completion: lock transaction and tank, validate nozzle/grade/tank consistency, withdraw
stock, update nozzle and pump counters, mark the transaction completed, then commit atomically.

Delivery completion: lock delivery and tank, validate grade and remaining capacity, receive stock,
record the receipt, update alerts, then commit atomically.
