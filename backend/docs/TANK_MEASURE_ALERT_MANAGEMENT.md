# Gestion des mesures de cuve et des alertes

## Objet

Cette documentation décrit le périmètre livré par la branche `feat/tank-measure-alerts`.

Le module permet de :

- saisir un relevé physique immuable d'une cuve ;
- comparer le relevé au stock théorique ;
- détecter les écarts anormaux ;
- produire et suivre les alertes de niveau de stock ;
- acquitter, investiguer et résoudre les alertes selon leur nature ;
- conserver une traçabilité complète des utilisateurs et des décisions.

Une mesure constitue un constat. Elle ne modifie jamais directement le stock théorique. Toute correction de stock doit passer par un `StockMovement` traçable.

## Modèle métier

### TankMeasure

Une mesure conserve :

- la cuve ;
- le stock physiquement mesuré ;
- le stock théorique au moment du relevé ;
- l'écart calculé par le serveur ;
- la température facultative ;
- le niveau d'eau facultatif ;
- une remarque facultative ;
- la date générée par le serveur ;
- l'utilisateur ayant effectué le relevé ;
- son statut `VALID` ou `INVALIDATED` ;
- les informations d'invalidation éventuelles.

La formule est :

```text
difference = measuredStock - theoreticalStock
```

Une différence négative représente un manque physique. Une différence positive représente un surplus physique.

### Alert

Une alerte conserve :

- un code unique ;
- la cuve concernée ;
- son type, sa gravité et son statut ;
- les valeurs observée et attendue ;
- la date d'ouverture et la dernière date de détection ;
- l'auteur et la date d'acquittement ;
- la note, l'auteur et la date d'investigation ;
- l'auteur, la date et le commentaire de résolution ;
- la mesure source lorsqu'il s'agit d'un écart de stock.

## Règles relatives aux mesures

1. Seuls `ADMIN` et `OPERATOR` peuvent saisir ou consulter des mesures.
2. Un `CASHIER` n'accède ni à la dernière mesure ni à l'historique physique.
3. La cuve doit appartenir au périmètre de station de l'utilisateur.
4. Le stock mesuré doit être positif ou nul.
5. Le stock mesuré ne peut pas dépasser la capacité physique totale de la cuve.
6. Le niveau d'eau doit être positif ou nul lorsqu'il est renseigné.
7. La température est enregistrée sans déclenchement automatique d'alerte dans cette version.
8. L'heure de mesure est générée par le serveur.
9. Le stock théorique et l'écart sont calculés par le serveur.
10. Une mesure ne peut pas être modifiée ou supprimée par l'API.
11. Une correction du stock passe exclusivement par `StockMovement`.

## Invalidation d'une mesure erronée

Une mesure erronée n'est jamais supprimée. Seul un `ADMIN` peut l'invalider avec un motif obligatoire.

L'invalidation conserve :

- la mesure originale ;
- la date d'invalidation ;
- l'administrateur responsable ;
- le motif.

Une mesure invalidée :

- reste visible dans l'historique ;
- n'est plus retournée comme dernière mesure valide ;
- ne peut pas être invalidée une seconde fois ;
- provoque la résolution automatique de l'alerte d'écart active dont elle est la source.

## Détection des écarts

Chaque cuve possède un `allowedDifferenceThreshold`.

Une alerte `STOCK_DISCREPANCY` est créée lorsque :

```text
abs(difference) > allowedDifferenceThreshold
```

La limite est inclusive : un écart exactement égal au seuil ne déclenche pas d'alerte.

La gravité est déterminée ainsi :

- `MEDIUM` si l'écart dépasse le seuil sans dépasser deux fois le seuil ;
- `HIGH` si l'écart dépasse strictement deux fois le seuil.

Dans cette version, ce second niveau joue le rôle de seuil d'autorisation : une alerte d'écart `HIGH` ne peut être résolue que par un `ADMIN`.

## Alertes de niveau de stock

Les alertes sont synchronisées après la création ou la mise à jour d'une cuve et après chaque mouvement de stock.

| Niveau de stock | Type d'alerte | Gravité |
|---|---|---|
| `NORMAL` | aucune | - |
| `LOW` | `LOW_STOCK` | `LOW` |
| `CRITICAL` | `CRITICAL_STOCK` | `HIGH` |
| `UNAVAILABLE` | `STOCK_UNAVAILABLE` | `HIGH` |
| `EMPTY` | `STOCK_EMPTY` | `HIGH` |

Une seule alerte de niveau est active pour la situation courante. Lors d'un changement de niveau, l'ancienne alerte est automatiquement résolue et la nouvelle est créée ou actualisée.

Les alertes de niveau ne peuvent pas être résolues manuellement. Tant que la condition existe, elle doit rester visible. Elles sont résolues automatiquement lorsque le stock change de niveau.

## Déduplication

Une seule alerte active du même type peut exister pour une cuve. Les statuts actifs sont `OPEN` et `ACKNOWLEDGED`.

Lors d'une nouvelle détection identique :

- l'alerte existante est réutilisée ;
- les valeurs, la gravité, le message et `lastDetectedAt` sont actualisés ;
- `createdAt` est conservé ;
- la mesure source est actualisée pour un écart de stock.

Cette unicité est protégée par le service et par un index unique partiel PostgreSQL.

## Cycle de vie d'une alerte

```text
OPEN -> ACKNOWLEDGED -> RESOLVED
```

### Acquittement

`ADMIN` et `OPERATOR` peuvent acquitter une alerte. L'acquittement indique que l'alerte a été vue et prise en charge ; il ne signifie pas que le problème est résolu.

Un nouvel acquittement d'une alerte déjà acquittée est sans effet. Une alerte résolue ne peut plus être acquittée.

### Investigation

`ADMIN` et `OPERATOR` peuvent ajouter ou actualiser une note d'investigation tant que l'alerte est active. La dernière note, son auteur et sa date sont conservés.

Une alerte résolue ne peut plus recevoir de note d'investigation.

### Résolution

- les alertes de niveau sont résolues exclusivement par le système ;
- une alerte `STOCK_DISCREPANCY` `MEDIUM` peut être résolue par `ADMIN` ou `OPERATOR` ;
- une alerte `STOCK_DISCREPANCY` `HIGH` exige un `ADMIN` ;
- un commentaire de résolution est obligatoire ;
- une alerte déjà résolue ne peut pas être résolue une seconde fois.

La résolution d'une alerte n'ajuste pas le stock. Si un ajustement est nécessaire, il doit être enregistré séparément. Les ajustements positifs et négatifs de cuve sont déjà réservés à l'`ADMIN`.

## Matrice d'autorisation

| Fonction | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Voir l'état synthétique d'une cuve | Oui | Oui | Oui |
| Saisir une mesure | Oui | Oui | Non |
| Voir la dernière mesure valide | Oui | Oui | Non |
| Voir l'historique des mesures | Oui | Oui | Non |
| Invalider une mesure | Oui | Non | Non |
| Voir toutes les alertes de la station | Oui | Oui | Non |
| Voir les alertes commerciales actives | Oui | Oui | Oui |
| Acquitter une alerte | Oui | Oui | Non |
| Documenter une investigation | Oui | Oui | Non |
| Résoudre un écart `MEDIUM` | Oui | Oui | Non |
| Résoudre un écart `HIGH` | Oui | Non | Non |
| Résoudre manuellement une alerte de niveau | Non | Non | Non |

Le `CASHIER` voit uniquement les alertes actives ayant un impact sur la vente : `CRITICAL_STOCK`, `STOCK_UNAVAILABLE` et `STOCK_EMPTY`. Il ne voit ni `LOW_STOCK` ni `STOCK_DISCREPANCY`.

Toutes les autorisations sont combinées au contrôle du périmètre de station.

## API REST

### Mesures

| Méthode | Route | Autorisation | Usage |
|---|---|---|---|
| `POST` | `/api/tanks/{tankId}/measures` | ADMIN, OPERATOR | Saisir une mesure |
| `GET` | `/api/tanks/{tankId}/measures/latest` | ADMIN, OPERATOR | Dernière mesure valide |
| `GET` | `/api/tanks/{tankId}/measures` | ADMIN, OPERATOR | Historique paginé, invalidées incluses |
| `PATCH` | `/api/tanks/{tankId}/measures/{measureId}/invalidate` | ADMIN | Invalider avec motif |

### Alertes

| Méthode | Route | Autorisation | Usage |
|---|---|---|---|
| `GET` | `/api/alerts/stations/{stationId}` | ADMIN, OPERATOR, CASHIER | Alertes de station filtrées selon le rôle |
| `GET` | `/api/alerts/tanks/{tankId}` | ADMIN, OPERATOR | Historique complet d'une cuve |
| `PATCH` | `/api/alerts/{alertId}/acknowledge` | ADMIN, OPERATOR | Acquitter |
| `PATCH` | `/api/alerts/{alertId}/investigation` | ADMIN, OPERATOR | Ajouter une note d'investigation |
| `PATCH` | `/api/alerts/{alertId}/resolve` | Selon gravité | Résoudre un écart avec commentaire |

Les listes et historiques utilisent la pagination Spring `Pageable`.

## Migrations Flyway

### V15

`V15__create_tank_measure_alert_management.sql` ajoute notamment :

- le stock théorique, l'écart, l'auteur et la remarque des mesures ;
- le cycle `ACKNOWLEDGED` des alertes ;
- les nouveaux types d'alertes de niveau ;
- les champs d'acquittement et de résolution ;
- les index d'historique et la contrainte de déduplication active.

### V16

`V16__harden_tank_measure_alert_authorizations.sql` ajoute :

- le statut et la traçabilité d'invalidation d'une mesure ;
- la note et la traçabilité d'investigation ;
- le lien entre une alerte d'écart et sa mesure source ;
- les contraintes SQL garantissant la cohérence de ces données ;
- les index associés.

## Tests automatisés

Les tests couvrent notamment :

- la création du relevé et le calcul de l'écart ;
- la conservation du stock théorique ;
- le refus d'une mesure supérieure à la capacité ;
- la détection et la gravité des écarts ;
- la création, la déduplication et la résolution automatique des alertes ;
- l'acquittement idempotent ;
- les notes d'investigation ;
- l'interdiction de résoudre manuellement une alerte de niveau ;
- l'obligation d'un administrateur pour un écart élevé ;
- l'invalidation traçable sans suppression ;
- la résolution de l'alerte issue d'une mesure invalidée ;
- les règles existantes de cuve et de mouvements de stock.

## Limites assumées de cette version

- aucune connexion automatique à une sonde ou à un équipement physique ;
- aucune alerte automatique basée sur la température ou le niveau d'eau ;
- une seule note d'investigation courante, et non un journal de plusieurs commentaires ;
- le seuil exigeant un administrateur est dérivé du seuil de différence de la cuve (`2 x allowedDifferenceThreshold`) ;
- aucune correction automatique du stock après une mesure ou une résolution.
