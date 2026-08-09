# Documentation du CRUD AppUser et de la sécurité

## 1. Objectif des changements

Cette évolution renforce la gestion des utilisateurs d'une station-service autour de trois principes :

1. un compte appartient à une station ;
2. seul un administrateur peut gérer les comptes de sa station ;
3. les opérations sensibles doivent être contrôlées, révocables et auditées.

Les changements concernent la création des codes utilisateur, les autorisations par rôle et station, le cycle de vie du mot de passe, la révocation des JWT, la suppression des comptes et la journalisation des actions sensibles.

## 2. Règles métier implémentées

### 2.1 Identification d'un utilisateur

Chaque utilisateur possède trois identifiants avec des responsabilités différentes :

- `id` : identifiant technique généré par PostgreSQL ;
- `code` : référence métier générée par le backend ;
- `username` : identifiant utilisé pour l'authentification.

Le code utilisateur suit le format :

```text
{CODE_STATION}-USR-{SEQUENCE}
```

Exemple :

```text
ST001-USR-0042
```

Le numéro provient de la séquence PostgreSQL `app_user_code_seq`. Une séquence garantit que deux créations simultanées ne reçoivent pas le même numéro.

Le code :

- est généré exclusivement par le backend ;
- est unique grâce à la contrainte existante sur `app_users.code` ;
- n'est plus accepté dans `AppUserCreateDTO` ;
- n'est plus modifiable dans `AppUserUpdateDTO` ;
- reste stable même lorsque le rôle de l'utilisateur change.

### 2.2 Création d'un utilisateur

La création est accessible uniquement à un utilisateur ayant l'autorité `ROLE_ADMIN`.

Le service exécute les opérations suivantes :

1. normalisation du `username` en minuscules ;
2. normalisation de l'email en minuscules ;
3. vérification de l'unicité du username et de l'email ;
4. récupération de la station demandée ;
5. vérification que l'administrateur appartient à cette station ;
6. génération atomique du code utilisateur ;
7. encodage BCrypt du mot de passe temporaire ;
8. création du compte avec le statut `ACTIVE` ;
9. activation de `mustChangePassword` ;
10. enregistrement d'une entrée d'audit `CREATED`.

Le frontend ne doit donc plus envoyer le champ `code`.

Exemple :

```http
POST /api/app-users
Authorization: Bearer <jwt-admin>
Content-Type: application/json
```

```json
{
  "firstName": "Alice",
  "lastName": "Martin",
  "username": "alice.martin",
  "email": "alice@station.com",
  "phone": "+33612345678",
  "password": "Temporaire123",
  "role": "CASHIER",
  "stationId": 1,
  "address": {
    "street": "10 rue Centrale",
    "city": "Paris",
    "country": "France"
  }
}
```

### 2.3 Périmètre de station

Le JWT contient les claims `userId` et `stationId`. `CurrentUserService` lit ces claims depuis le contexte Spring Security.

Pour chaque opération d'administration, le service compare la station de l'administrateur avec celle de la cible. Une différence provoque un refus d'accès.

Un administrateur ne peut donc pas :

- créer un utilisateur dans une autre station ;
- consulter les utilisateurs d'une autre station ;
- modifier un utilisateur d'une autre station ;
- changer le statut ou le mot de passe d'un utilisateur d'une autre station ;
- supprimer un utilisateur d'une autre station.

Cette version ne contient pas encore de rôle `SUPER_ADMIN` global.

### 2.4 Modification d'un utilisateur

La modification reste partielle avec :

```http
PATCH /api/app-users/{appUserId}
```

Seuls les champs non nuls sont modifiés. Le code et le mot de passe ne font pas partie de cette opération.

Les protections ajoutées sont :

- seul un administrateur peut appeler la route ;
- la cible doit appartenir à la même station ;
- un administrateur ne peut pas modifier son propre rôle ;
- username et email restent uniques ;
- la station cible doit exister et rester dans le périmètre de l'administrateur ;
- la station doit toujours conserver au moins un administrateur actif.

Une modification réussie génère l'audit `UPDATED`.

### 2.5 Gestion des statuts

La route reste :

```http
PATCH /api/app-users/{appUserId}/status
```

Les règles appliquées sont :

- seul un administrateur peut modifier un statut ;
- la cible doit appartenir à sa station ;
- affecter le statut déjà présent est refusé ;
- un compte `TERMINATED` ne peut plus changer de statut ;
- un administrateur ne peut pas désactiver son propre compte ;
- le dernier administrateur actif d'une station ne peut pas être désactivé ou terminé.

Un changement de statut incrémente `tokenVersion`. Tous les JWT déjà remis à l'utilisateur deviennent immédiatement invalides.

L'action génère l'audit `STATUS_CHANGED`.

### 2.6 Changement personnel du mot de passe

La nouvelle route personnelle est :

```http
PATCH /api/app-users/me/password
```

Elle est accessible à tout utilisateur authentifié, y compris lorsqu'un changement de mot de passe temporaire est obligatoire.

Requête :

```json
{
  "currentPassword": "Temporaire123",
  "newPassword": "NouveauSecret456"
}
```

Le service :

1. identifie l'utilisateur avec le claim JWT `userId` ;
2. compare `currentPassword` au hash BCrypt enregistré ;
3. encode le nouveau mot de passe ;
4. positionne `mustChangePassword` à `false` ;
5. incrémente `tokenVersion` ;
6. enregistre l'audit `PASSWORD_CHANGED`.

Le JWT utilisé pour effectuer le changement devient invalide. L'utilisateur doit se reconnecter avec son nouveau mot de passe.

### 2.7 Réinitialisation administrative du mot de passe

La réinitialisation d'un autre compte utilise une route séparée :

```http
PATCH /api/app-users/{appUserId}/password-reset
```

Requête :

```json
{
  "temporaryPassword": "NouveauTemp123"
}
```

Les règles sont :

- seul un administrateur peut l'effectuer ;
- la cible doit appartenir à la même station ;
- un administrateur ne peut pas utiliser cette route pour son propre compte ;
- le mot de passe temporaire est encodé avec BCrypt ;
- `mustChangePassword` repasse à `true` ;
- `tokenVersion` est incrémenté pour révoquer les anciens JWT.

L'action génère l'audit `PASSWORD_RESET`.

### 2.8 Premier mot de passe obligatoire

Le champ `must_change_password` est ajouté à `app_users`.

Lorsqu'il vaut `true`, `JwtAuthenticationFilter` refuse toutes les requêtes protégées avec une réponse `403`, sauf :

```http
PATCH /api/app-users/me/password
```

L'utilisateur doit donc changer le mot de passe temporaire avant d'utiliser l'application.

### 2.9 Révocation des JWT

Le champ `token_version` est ajouté à `app_users`. Sa valeur est également intégrée au JWT lors de la connexion.

Pour chaque requête authentifiée, le filtre vérifie :

- que l'utilisateur existe toujours ;
- que son statut est `ACTIVE` ;
- que la version du token correspond à celle enregistrée en base.

Le token est refusé avec une réponse `401` si l'une de ces conditions échoue.

La version est incrémentée après :

- un changement de statut ;
- un changement personnel de mot de passe ;
- une réinitialisation administrative du mot de passe.

Cette vérification ajoute une lecture de `app_users` par requête authentifiée. Ce coût permet une révocation immédiate, contrairement à un JWT totalement autonome qui resterait valide jusqu'à son expiration.

### 2.10 Protection du dernier administrateur

Avant de changer le rôle, la station ou le statut d'un administrateur actif, le service compte les administrateurs actifs de sa station.

L'opération est refusée si elle laisserait la station sans administrateur actif.

Cette règle s'applique également à la suppression.

### 2.11 Suppression d'un utilisateur

La suppression physique est réservée aux comptes créés par erreur et jamais activés. Un compte est considéré comme activé dès que l'utilisateur termine son premier changement de mot de passe ; la date est enregistrée dans `activated_at`.

Elle est refusée si :

- la cible se trouve dans une autre station ;
- l'administrateur tente de supprimer son propre compte ;
- la suppression retirerait le dernier administrateur actif ;
- le compte possède déjà une date `activated_at` ;
- l'utilisateur est opérateur d'une transaction ;
- l'utilisateur est caissier d'une transaction ;
- l'utilisateur est caissier d'une vente.

Tous les comptes déjà activés doivent être placés dans le statut `TERMINATED`. La suppression n'est possible que pendant la phase initiale, avant la première activation, et seulement en l'absence de toute activité métier.

Une suppression autorisée génère l'audit `DELETED` avant la suppression de l'entité.

## 3. Autorisation HTTP

`SecurityConfig` applique maintenant les règles suivantes :

| Route | Accès |
|---|---|
| `POST /api/auth/login` | Public |
| Swagger et OpenAPI | Public |
| `PATCH /api/app-users/me/password` | Utilisateur authentifié |
| `/api/app-users/**` | `ROLE_ADMIN` |
| Autres routes | Utilisateur authentifié |

`@EnableMethodSecurity` a également été activé. Les méthodes du contrôleur utilisateur utilisent `@PreAuthorize` pour expliciter leurs autorisations.

Le claim `roles` du JWT contient des valeurs comme `ROLE_ADMIN`. Le `JwtAuthenticationConverter` conserve ces autorités sans ajouter un préfixe supplémentaire.

## 4. Validation JWT RSA

Le JWT est signé avec la clé RSA privée et vérifié avec la clé publique.

Les claims produits sont maintenant :

```json
{
  "iss": "station-management",
  "sub": "alice.martin",
  "userId": 15,
  "stationId": 1,
  "roles": ["ROLE_CASHIER"],
  "mustChangePassword": true,
  "tokenVersion": 0,
  "iat": 1786300000,
  "exp": 1786303600
}
```

Le décodeur vérifie désormais explicitement l'issuer `station-management`, en plus de la signature et des contraintes temporelles du token.

## 5. Journal d'audit

La table `app_user_audits` conserve :

- l'identifiant de l'auteur de l'action ;
- l'identifiant de l'utilisateur ciblé ;
- le type d'action ;
- un détail court ;
- la date et l'heure.

Actions actuellement enregistrées :

```text
CREATED
UPDATED
STATUS_CHANGED
PASSWORD_CHANGED
PASSWORD_RESET
DELETED
```

Les identifiants d'auteur et de cible sont volontairement conservés comme valeurs d'audit sans clé étrangère. Une clé étrangère empêcherait la suppression physique d'un utilisateur dont l'identifiant apparaît dans l'historique d'audit.

## 6. Migrations de base de données

La migration `V8__secure_app_user_lifecycle.sql` réalise les opérations suivantes :

```sql
CREATE SEQUENCE IF NOT EXISTS public.app_user_code_seq;

ALTER TABLE public.app_users
    ADD COLUMN must_change_password boolean NOT NULL DEFAULT true,
    ADD COLUMN token_version bigint NOT NULL DEFAULT 0;
```

Elle crée également la table `app_user_audits` et son index sur `target_user_id`.

Conséquence importante : les utilisateurs déjà présents reçoivent `must_change_password = true`. Ils devront changer leur mot de passe après leur prochaine connexion.

Avant d'appliquer V8, il faut résoudre l'incohérence Flyway actuellement présente dans la base locale : l'historique contient une migration appliquée nommée `insert test data` qui n'est plus disponible dans les emplacements de migration du projet. Il ne faut pas lancer `flyway repair` aveuglément ; il faut d'abord retrouver la migration supprimée ou confirmer qu'elle doit réellement être marquée comme supprimée.

La migration `V9__restrict_app_user_deletion_to_unactivated_accounts.sql` ajoute `activated_at`. Les comptes déjà présents sont considérés comme activés et reçoivent la date de migration. Ils ne pourront donc plus être supprimés physiquement et devront utiliser le statut `TERMINATED`. Les nouveaux comptes conservent `activated_at = null` jusqu'à leur premier changement obligatoire de mot de passe.

## 7. Fichiers ajoutés

- `dto/appuser/AppUserPasswordResetDTO.java` : mot de passe temporaire fourni lors d'une réinitialisation administrative ;
- `entities/AppUserAudit.java` : entité du journal d'audit ;
- `repository/AppUserAuditRepository.java` : accès JPA au journal d'audit ;
- `security/CurrentUserService.java` : lecture de `userId` et `stationId` depuis le JWT ;
- `db/migration/V8__secure_app_user_lifecycle.sql` : évolution du schéma PostgreSQL.
- `db/migration/V9__restrict_app_user_deletion_to_unactivated_accounts.sql` : suivi de l'activation et restriction de la suppression physique.

## 8. Fichiers principaux modifiés

- `AppUserController.java` : autorisations et séparation des deux opérations de mot de passe ;
- `AppUserService.java` : nouvelles signatures `changeOwnPassword` et `resetPassword` ;
- `AppUserServiceImpl.java` : règles métier, génération du code, périmètre station, audits et protection du dernier administrateur ;
- `AppUser.java` : ajout de `mustChangePassword`, `tokenVersion` et `activatedAt` pour gérer l'activation, la révocation et la suppression ;
- `AppUserCreateDTO.java` : suppression du code fourni par le client ;
- `AppUserUpdateDTO.java` : suppression de la modification du code ;
- `AppUserPasswordUpdateDTO.java` : ajout de l'ancien mot de passe ;
- `AppUserResponseDTO.java` : exposition de `mustChangePassword` ;
- `AppUserMapper.java` : ignorance explicite des champs générés par le service ;
- `AppUserRepository.java` : séquence métier et comptage des administrateurs actifs ;
- `SaleRepository.java` : détection des ventes liées à un caissier ;
- `CustomUserDetails.java` : exposition des informations nécessaires au JWT ;
- `JwtService.java` : ajout de `mustChangePassword` et `tokenVersion` aux claims ;
- `JwtAuthenticationFilter.java` : validation de l'état courant du compte et blocage du mot de passe temporaire ;
- `SecurityConfig.java` : autorisation par rôle, sécurité de méthode et validation de l'issuer.

## 9. Tests et validation

La commande utilisée est :

```powershell
mvn.cmd "-Dmaven.repo.local=C:\Users\dell\.m2\repository" -o test
```

Résultat :

```text
Tests exécutés : 6
Échecs : 0
Erreurs : 0
Ignorés : 1
Build : SUCCESS
```

Les cinq tests unitaires de `AppUserServiceImplTest` réussissent.

`StationManagementApplicationTests` est temporairement désactivé, car ce test de contexte se connectait à la base PostgreSQL de développement. Il échouait sur l'historique Flyway externe au test. Un test automatique ne devrait ni dépendre de la base personnelle du développeur ni risquer de la modifier. La solution durable consiste à lui fournir une base d'intégration isolée, par exemple avec Testcontainers PostgreSQL.

## 10. Limites et évolutions recommandées

Les règles demandées sont implémentées, mais les améliorations suivantes restent pertinentes :

- ajouter un rôle `SUPER_ADMIN` si une administration multi-stations est nécessaire ;
- remplacer le mot de passe temporaire choisi manuellement par un processus d'invitation à durée limitée ;
- ajouter des tests MockMvc couvrant explicitement les réponses `401` et `403` ;
- utiliser Testcontainers pour tester la migration Flyway et les contraintes PostgreSQL ;
- ajouter une route de consultation paginée du journal d'audit ;
- privilégier `TERMINATED` et réserver `DELETE` aux comptes créés par erreur ;
- définir une politique de complexité de mot de passe plus forte si les exigences métier l'imposent.

## 11. Résumé du flux complet

```text
ADMIN connecté
    -> crée un utilisateur de sa station
    -> le backend génère STATION-USR-SEQUENCE
    -> BCrypt encode le mot de passe temporaire
    -> mustChangePassword = true
    -> audit CREATED

Nouvel utilisateur
    -> se connecte
    -> reçoit un JWT avec tokenVersion et mustChangePassword
    -> ne peut appeler que /api/app-users/me/password
    -> fournit l'ancien mot de passe temporaire
    -> le backend encode le nouveau mot de passe
    -> mustChangePassword = false
    -> tokenVersion est incrémenté
    -> l'ancien JWT est révoqué
    -> l'utilisateur se reconnecte

Requête authentifiée suivante
    -> signature, expiration et issuer JWT vérifiés
    -> utilisateur rechargé depuis la base
    -> statut ACTIVE et tokenVersion vérifiés
    -> rôle et périmètre station appliqués
```
