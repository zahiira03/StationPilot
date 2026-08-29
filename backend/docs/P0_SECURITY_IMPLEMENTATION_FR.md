# Documentation P0 — Sécurité, rôles et cloisonnement par station

## 1. Objectif de cette étape

Cette étape sécurise les modules `Station`, `Pump`, `Nozzle` et `Grade` du backend Station Management System.

Elle répond à deux questions pour chaque requête :

1. L'utilisateur connecté possède-t-il le rôle nécessaire pour réaliser l'action ?
2. La ressource demandée appartient-elle à la station de cet utilisateur ?

Les contrôles de rôle sont placés dans les contrôleurs avec `@PreAuthorize`. Les contrôles d'appartenance à une station sont placés dans les services avec `CurrentUserService`.

## 2. Règles fonctionnelles retenues

### 2.1 Station

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Créer une station | Oui | Non | Non |
| Consulter les stations créées par l'utilisateur | Oui | Non | Non |
| Consulter sa station par identifiant | Oui | Oui | Oui |
| Modifier une station | Oui | Non | Non |
| Supprimer une station | Oui | Non | Non |

Pour un administrateur, la consultation par identifiant, la modification et la suppression vérifient que la station a été créée par cet administrateur. Pour un opérateur ou un caissier, la consultation par identifiant vérifie que la station correspond à celle du JWT.

La création et `findAll` sont réservés au rôle `ADMIN`. Lors de la création, l'utilisateur connecté est enregistré dans `Station.createdBy`. `findAll` filtre ensuite sur cet identifiant et ne retourne que ses stations.

```text
Station.createdBy -> AppUser
```

Pour préserver les données existantes, la migration autorise temporairement `created_by_user_id` à être nul. Les anciennes stations sans créateur connu ne sont retournées dans la liste d'aucun administrateur.

### 2.2 Pump

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Créer | Oui | Non | Non |
| Consulter | Oui | Oui | Oui |
| Modifier les informations | Oui | Non | Non |
| Modifier le statut | Oui | Oui | Non |
| Supprimer | Oui | Non | Non |

Même lorsqu'un `OPERATOR` est autorisé à changer le statut, il ne peut agir que sur une pompe de sa station.

### 2.3 Nozzle

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Créer | Oui | Non | Non |
| Consulter | Oui | Oui | Oui |
| Modifier les informations | Oui | Non | Non |
| Modifier le statut | Oui | Oui | Non |
| Supprimer | Oui | Non | Non |

Le service vérifie la station avec la chaîne `Nozzle -> Pump -> Station`.

### 2.4 Grade

| Action | ADMIN | OPERATOR | CASHIER |
|---|---:|---:|---:|
| Créer | Oui | Non | Non |
| Consulter | Oui | Oui | Oui |
| Modifier | Oui | Non | Non |
| Modifier le prix | Oui | Non | Non |
| Supprimer | Oui | Non | Non |

Il n'existe volontairement aucune relation directe entre `Grade` et `Station`.

L'appartenance à une station est déterminée par :

```text
Grade -> Tank -> Station
```

Les contrôles et les requêtes utilisent donc des expressions comme :

```java
grade.getTank().getStation().getId()
```

et des méthodes Spring Data comme :

```java
existsByCodeAndTank_Station_Id(...)
findAllByTank_Station_IdOrderByCodeAsc(...)
```

## 3. Contrôle des rôles

La sécurité par rôle est déclarée avec `@PreAuthorize` au niveau des endpoints.

Exemple d'une action réservée à l'administrateur :

```java
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
```

Exemple du changement de statut autorisé à l'administrateur et à l'opérateur :

```java
@PatchMapping("/{pumpId}/status")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
```

Exemple d'une consultation accessible aux trois rôles :

```java
@GetMapping("/{pumpId}")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'CASHIER')")
```

La sécurité par méthode est activée par `@EnableMethodSecurity` dans `SecurityConfig`.

## 4. Cloisonnement des données par station

Le rôle seul ne suffit pas. Un `ADMIN` ou un `OPERATOR` ne doit pas pouvoir manipuler les équipements d'une autre station.

Chaque service récupère d'abord la ressource, puis vérifie sa station :

```java
Pump pump = pumpRepository.findById(pumpId)
        .orElseThrow(...);

currentUserService.requireSameStation(
        pump.getStation().getId()
);
```

Pour les autres ressources :

```text
Station : station.getId()
Pump    : pump.getStation().getId()
Nozzle  : nozzle.getPump().getStation().getId()
Grade   : grade.getTank().getStation().getId()
```

Le cas `Station` dépend du rôle : propriété `createdBy` pour un administrateur, ou correspondance avec le `stationId` du JWT pour un opérateur/caissier.

Ce contrôle se trouve dans les services afin qu'il reste actif même si une méthode métier est appelée depuis un autre contrôleur ou un futur composant.

## 5. Rôle de CurrentUserService

`CurrentUserService` centralise la lecture du contexte de sécurité de l'utilisateur connecté.

Il récupère les claims du JWT :

```text
userId    : identifiant de l'utilisateur connecté
stationId : identifiant de sa station
```

Méthodes disponibles :

```java
currentUserService.userId();
currentUserService.stationId();
currentUserService.requireSameStation(targetStationId);
```

`requireSameStation` compare la station du JWT avec celle de la ressource. Si elles sont différentes, le service déclenche une `AccessDeniedException`.

## 6. Gestion standardisée des erreurs 401 et 403

### 6.1 RestAuthenticationEntryPoint — HTTP 401

`RestAuthenticationEntryPoint` est utilisé lorsque l'identité du client ne peut pas être acceptée.

Cas concernés :

- aucun token envoyé ;
- token invalide ou expiré ;
- token révoqué par `tokenVersion` ;
- compte absent ou inactif.

Exemple de réponse :

```json
{
  "timestamp": "2026-08-13T21:00:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentication is required"
}
```

### 6.2 RestAccessDeniedHandler — HTTP 403

`RestAccessDeniedHandler` est utilisé lorsque le client est authentifié, mais que l'action lui est interdite.

Cas concernés :

- rôle insuffisant ;
- tentative d'accès à une autre station ;
- accès à un endpoint interdit avant le changement obligatoire du mot de passe.

Exemple de réponse :

```json
{
  "timestamp": "2026-08-13T21:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "You are not authorized to perform this action"
}
```

Résumé :

```text
401 Unauthorized : l'identité n'est pas valide ou est absente.
403 Forbidden    : l'identité est valide, mais l'action est interdite.
```

### 6.3 GlobalExceptionHandler

Un gestionnaire `AccessDeniedException` a également été ajouté à `GlobalExceptionHandler`. Il traite les refus déclenchés dans la couche service, notamment par `CurrentUserService`.

Les handlers Spring Security traitent les refus produits dans la chaîne de filtres, tandis que `GlobalExceptionHandler` traite principalement les exceptions produites pendant l'exécution des contrôleurs et services.

## 7. Validation des tokens actifs

`JwtAuthenticationFilter` vérifie à chaque requête authentifiée :

- que le claim `userId` existe ;
- que l'utilisateur existe toujours en base ;
- que son statut est `ACTIVE` ;
- que le `tokenVersion` du JWT correspond à celui de l'utilisateur ;
- que le changement obligatoire du mot de passe a été effectué, sauf pour l'endpoint prévu à cet effet.

Les erreurs de ce filtre utilisent maintenant les mêmes réponses JSON 401/403 que le reste de l'API.

## 8. Unicité du code Grade

Le modèle actuel conserve la contrainte historique globale :

```sql
UNIQUE (grades.code)
```

Le service vérifie néanmoins le code en suivant `Grade -> Tank -> Station`.

Une contrainte PostgreSQL simple ne peut pas garantir `UNIQUE(station_id, code)` sans `station_id` dans `grades`, car PostgreSQL ne crée pas de contrainte `UNIQUE` traversant une autre table. Comme le projet ne souhaite pas de relation directe `Grade -> Station`, aucune migration ajoutant `station_id` à `grades` n'a été conservée.

Conséquence actuelle : un même code de carburant ne peut pas être réutilisé dans deux stations. Cette règle devra être confirmée avant la production.

## 9. Contrat avec le module Tank

Le collaborateur reste responsable de `Tank` et de sa logique métier.

Les modules externes ne devront pas modifier directement `Tank.currentStock`. L'intégration prévue passe par un service dédié :

```java
public interface TankStockService {
    TankResponseDto withdraw(Long tankId, BigDecimal volume);
    TankResponseDto receive(Long tankId, BigDecimal volume);
    TankResponseDto recordMeasure(Long tankId, BigDecimal measuredStock);
    boolean hasAvailableStock(Long tankId, BigDecimal requestedVolume);
}
```

Règles attendues :

- volume strictement positif ;
- stock jamais négatif ;
- capacité jamais dépassée ;
- contrôle de la station ;
- mise à jour transactionnelle ;
- protection contre les appels concurrents ;
- aucune double diminution du stock ;
- création des alertes lors du franchissement des seuils.

Ce contrat est documenté mais n'est pas encore implémenté, afin de ne pas empiéter sur le périmètre Tank du collaborateur.

## 10. Fichiers principaux concernés

### Contrôleurs

- `StationController.java`
- `PumpController.java`
- `NozzleController.java`
- `GradeController.java`

### Services

- `StationServiceImpl.java`
- `PumpServiceImpl.java`
- `NozzleServiceImpl.java`
- `GradeServiceImpl.java`
- `CurrentUserService.java`

### Configuration et erreurs

- `SecurityConfig.java`
- `JwtAuthenticationFilter.java`
- `RestAuthenticationEntryPoint.java`
- `RestAccessDeniedHandler.java`
- `GlobalExceptionHandler.java`

### Tests

- `CurrentUserServiceTest.java`
- `StationServiceImplTest.java`

## 11. Vérification effectuée

Commande utilisée :

```powershell
.\mvnw.cmd test
```

Dernier résultat :

```text
Tests exécutés : 13
Réussis         : 12
Échecs          : 0
Erreurs         : 0
Ignorés         : 1
Build           : SUCCESS
```

Le test ignoré est le test de chargement global du contexte déjà désactivé dans le projet.

## 12. Travaux restant à réaliser

1. Ajouter des tests `MockMvc` pour chaque rôle et chaque endpoint sensible.
2. Tester explicitement les accès interstations pour Pump, Nozzle et Grade.
3. Décider si `Grade.code` doit être globalement unique ou réutilisable par station.
4. Implémenter le contrat `TankStockService` avec le collaborateur.
5. Ajouter les règles de sécurité aux futurs modules Transaction, Delivery, Alert et Sale.
6. Ajouter des tests d'intégration PostgreSQL avec Testcontainers.
7. Décider comment attribuer un créateur aux stations historiques dont `created_by_user_id` est nul.
