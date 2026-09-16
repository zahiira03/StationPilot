# Fournisseurs et réceptions de carburant

## Périmètre

Le module gère les fournisseurs externes, les bons de livraison, les lignes reçues par cuve et l'augmentation contrôlée du stock. Une réception peut contenir plusieurs carburants et plusieurs cuves.

## Principes

- Un fournisseur est global et n'appartient pas à une station.
- Une réception appartient à une seule station et à un fournisseur actif.
- Seul un `ADMIN` crée le dossier et choisit le fournisseur.
- `ADMIN` et `OPERATOR` réalisent les opérations physiques.
- Seul un `ADMIN` valide, rejette ou annule définitivement.
- Le `CASHIER` n'a aucun accès au module.
- Une réception validée est immuable.

## Fournisseur

Les statuts sont `ACTIVE`, `INACTIVE`, `SUSPENDED` et `BLACKLISTED`. Seul un fournisseur `ACTIVE` peut être utilisé dans une nouvelle réception. Les fournisseurs ne sont pas supprimés afin de préserver l'historique.

## Tolérance

Chaque station possède `deliveryTolerancePercentage`, égal à `0,5 %` par défaut et configurable par l'ADMIN. La valeur est copiée dans la réception à sa création : une modification future de la station ne change donc pas l'analyse d'un ancien dossier.

## Cycle de vie

```text
DRAFT -> IN_RECEPTION -> PENDING_VALIDATION -> VALIDATED
                                      \------> REJECTED
DRAFT ---------------------------------------> CANCELLED
```

- `DRAFT` : dossier et lignes préparés.
- `IN_RECEPTION` : déchargement en cours ; les cuves concernées sont verrouillées pour les autres opérations de stock.
- `PENDING_VALIDATION` : toutes les lignes sont complètes et attendent l'ADMIN.
- `VALIDATED` : mouvements de stock créés atomiquement.
- `REJECTED` : aucun stock ajouté.
- `CANCELLED` : brouillon abandonné avant déchargement.

## Quantités par ligne

- `documentQuantity` : quantité du bon fournisseur, conservée pour la facture et les réclamations.
- `meterQuantity` : compteur camion facultatif, preuve complémentaire.
- `measuredQuantity` : différence entre les mesures physiques après et avant.
- `acceptedQuantity` : égale automatiquement à `measuredQuantity` et jamais saisie manuellement.
- `differenceQuantity = acceptedQuantity - documentQuantity`.
- `differencePercentage = abs(differenceQuantity) / documentQuantity * 100`.

La règle unique est :

```text
acceptedQuantity = measuredStockAfter - measuredStockBefore
```

Les deux mesures doivent être valides, appartenir à la même cuve et être chronologiquement ordonnées. La quantité calculée doit être strictement positive.

Une quantité acceptée inférieure à la quantité du bon constitue une réception partielle. Le stock utilise la quantité acceptée, tandis que la quantité du bon reste conservée comme quantité déclarée/facturée.

## Écarts

Le système calcule automatiquement l'écart en litres et en pourcentage. Si le pourcentage dépasse l'instantané de tolérance de la réception, un rapport d'incident est obligatoire avant soumission.

L'opérateur ne peut remplacer la quantité calculée. En cas de mauvaise mesure, la mesure doit être invalidée et remplacée avant la validation.

## Validation et stock

La validation ADMIN :

1. verrouille toutes les cuves dans un ordre stable ;
2. revérifie les mesures et l'état des cuves ;
3. vérifie la capacité utilisable ;
4. crée un mouvement `DELIVERY_RECEIPT` par ligne ;
5. augmente `Tank.currentStock` de `acceptedQuantity` ;
6. recalcule le niveau et les alertes de stock ;
7. résout l'alerte temporaire éventuellement créée par la mesure après réception ;
8. valide toutes les lignes dans une seule transaction.

Chaque mouvement possède une clé idempotente dérivée de la réception et de la ligne. Une réception déjà validée est retournée sans ajouter une seconde fois le stock.

## Verrouillage opérationnel

Une cuve liée à une réception `IN_RECEPTION` ou `PENDING_VALIDATION` refuse :

- les mouvements manuels ;
- les transferts entrants et sortants ;
- la modification de la cuve ;
- le changement de son statut.

Ce verrou empêche que des mouvements concurrents rendent faux le calcul entre les mesures avant et après.

## Autorisations

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Gérer les fournisseurs | Oui | Non | Non |
| Consulter les fournisseurs | Oui | Actifs et consultation | Non |
| Créer une réception et choisir le fournisseur | Oui | Non | Non |
| Ajouter les lignes du brouillon | Oui | Oui | Non |
| Démarrer et compléter le déchargement | Oui | Oui | Non |
| Signaler un incident | Oui | Oui | Non |
| Soumettre pour validation | Oui | Oui | Non |
| Valider, rejeter ou annuler | Oui | Non | Non |
| Voir l'historique de sa station | Oui | Oui | Non |

L'opérateur ne voit que l'historique opérationnel de sa station. Tous les accès restent soumis au contrôle de station existant.

## API principale

### Fournisseurs

- `POST /api/suppliers`
- `PUT /api/suppliers/{id}`
- `PATCH /api/suppliers/{id}/status`
- `GET /api/suppliers/{id}`
- `GET /api/suppliers?activeOnly=true`

### Réceptions

- `POST /api/delivery-receipts`
- `POST /api/delivery-receipts/{id}/details`
- `DELETE /api/delivery-receipts/{id}/details/{detailId}` (brouillon uniquement)
- `PATCH /api/delivery-receipts/{id}/start`
- `PATCH /api/delivery-receipts/{id}/details/{detailId}/complete`
- `PATCH /api/delivery-receipts/{id}/issue`
- `PATCH /api/delivery-receipts/{id}/submit`
- `PATCH /api/delivery-receipts/{id}/validate`
- `PATCH /api/delivery-receipts/{id}/reject`
- `PATCH /api/delivery-receipts/{id}/cancel`
- `GET /api/delivery-receipts/{id}`
- `GET /api/delivery-receipts/stations/{stationId}`

## Limites de cette version

- Le paiement et la facture fournisseur ne sont pas encore gérés.
- Le compteur camion reste facultatif et ne modifie jamais le stock.
- Une correction après validation passe par un mouvement d'ajustement ADMIN séparé.
- Le verrouillage couvre les mouvements de stock déjà implémentés ; le futur workflow de vente carburant devra vérifier la même règle avant distribution.
