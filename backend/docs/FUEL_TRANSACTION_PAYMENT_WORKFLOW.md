# Distribution et paiement du carburant

## Périmètre

Ce module gère la distribution physique du carburant, la création de la dette correspondante et son encaissement. Il sépare volontairement :

- `Transaction` : ce qui est demandé, autorisé et réellement distribué au pistolet ;
- `Sale` de type `FUEL` : la dette créée après la distribution ;
- `SalePayment` : chaque tentative d'encaissement, réussie ou échouée ;
- `StockMovement` de type `FUEL_SALE` : la preuve de la diminution de la cuve.

Le remboursement d'une vente carburant n'appartient pas à cette première version.

## Rôles

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Créer, démarrer ou terminer une distribution | Oui | Oui | Non |
| Annuler une distribution encore créée | Oui | Oui | Non |
| Consulter une transaction de sa station | Oui | Oui | Oui |
| Encaisser et enregistrer un échec de paiement | Non | Non | Oui |
| Signaler un impayé | Non | Non | Oui |
| Confirmer définitivement l'impayé | Oui | Non | Non |

Les contrôles de service vérifient aussi l'accès à la station. Pour un ADMIN, la station doit lui appartenir ; pour les autres rôles, elle doit correspondre à la station du jeton JWT.

## Cycle de distribution

```text
CREATED -> DISPENSING -> DISPENSED
    |
    +-> CANCELLED
```

- `CREATED` : prix et volume maximal autorisé sont figés ; aucun stock n'est encore retiré.
- `DISPENSING` : le pistolet passe à `FUELLING`.
- `DISPENSED` : le volume réel est confirmé, la cuve diminue, le mouvement de stock et la vente sont créés, puis le pistolet revient à `IDLE`.
- `CANCELLED` : autorisé uniquement avant le démarrage ; aucun stock ni vente n'est créé.

Une distribution déjà démarrée ne peut pas être simplement annulée, car un volume physique peut déjà avoir été délivré. Elle doit être terminée avec le volume réel.

## Demande client et stock disponible

La demande est exprimée soit en litres (`VOLUME`), soit en dirhams (`AMOUNT`), jamais avec les deux valeurs. Pour une demande en montant :

```text
volume demandé = montant demandé / prix du litre figé
```

Le volume vendable est calculé avec le stock physiquement présent, le minimum opérationnel non vendable et les volumes déjà autorisés sur les autres distributions actives de la même cuve :

```text
volume vendable = stock courant - minimum opérationnel - réservations actives
```

Si la demande dépasse ce volume, l'API retourne le volume et le montant maximaux disponibles. L'opérateur doit demander l'accord du client. Une seconde demande avec `acceptMaximumAvailable=true` autorise alors uniquement le maximum disponible.

Une vente normale est bloquée lorsque :

- le pistolet n'est pas `IDLE` ;
- la pompe n'est pas `ACTIVE` ;
- la cuve n'est pas opérationnelle ;
- le niveau de la cuve est `CRITICAL`, `UNAVAILABLE` ou `EMPTY` ;
- une réception est en cours ou en attente de validation sur la cuve ;
- le pistolet possède déjà une transaction active.

Les verrous pessimistes sur le pistolet et la cuve, complétés par une contrainte SQL sur les transactions actives, protègent les opérations concurrentes.

## Confirmation du volume réel

Le volume réel doit être strictement positif et ne peut pas dépasser le volume autorisé. Il peut être inférieur lorsque le réservoir du véhicule est plein avant d'atteindre la demande initiale.

À la confirmation :

1. le stock disponible est revérifié sous verrou ;
2. `currentStock` est diminué du volume réel ;
3. le niveau de stock et les alertes sont recalculés ;
4. un unique `StockMovement(FUEL_SALE)` est créé avec le stock avant/après ;
5. une `Sale(FUEL, PAYMENT_PENDING)` est créée pour `volume réel × prix figé`.

La clé `FUEL-TX-{id}` et la contrainte d'unicité des mouvements empêchent un double mouvement de stock.

## Paiement

Le paiement intervient uniquement après `DISPENSED`. Le caissier doit avoir une session de caisse ouverte. Les paiements fractionnés et plusieurs méthodes successives sont autorisés.

États de la vente carburant :

```text
PAYMENT_PENDING -> PARTIALLY_PAID -> PAID
        |                |
        +----------------+-> UNPAID (après signalement CASHIER et confirmation ADMIN)
```

- une tentative `COMPLETED` augmente `amountPaid` ;
- une tentative `FAILED` ne modifie pas le montant payé, mais reste enregistrée avec son motif ;
- le paiement électronique exige une référence externe ;
- le paiement en espèces conserve le montant reçu et la monnaie rendue ;
- chaque paiement conserve son caissier et sa session, y compris si le règlement est poursuivi lors d'une session ultérieure ;
- aucune annulation de stock n'est effectuée en cas d'échec ou d'impayé : le carburant a déjà été livré.

Les clés d'opération fournies par le client API rendent la création de transaction et les tentatives de paiement idempotentes.

## API REST

Base : `/api/fuel-transactions`

| Méthode et chemin | Usage |
|---|---|
| `POST /` | créer une demande et réserver le volume autorisé |
| `PATCH /{id}/start` | démarrer la distribution |
| `PATCH /{id}/complete` | confirmer le volume réel |
| `PATCH /{id}/cancel` | annuler une transaction `CREATED` avec motif |
| `POST /{id}/payments` | enregistrer une tentative d'encaissement |
| `PATCH /{id}/report-unpaid` | signaler l'incident d'impayé |
| `PATCH /{id}/confirm-unpaid` | confirmer l'impayé par un ADMIN |
| `GET /{id}` | consulter une transaction |
| `GET /stations/{stationId}` | consulter l'historique paginé d'une station |

## Migration

La migration Flyway `V18__create_fuel_transaction_payment_workflow.sql` transforme l'ancienne table `transactions` et enrichit `sales` et `sale_payments`. Elle s'arrête explicitement si d'anciennes transactions sont présentes, car leur conversion automatique ne permettrait pas de reconstruire avec certitude le volume autorisé, le volume réel et la dette associée.

