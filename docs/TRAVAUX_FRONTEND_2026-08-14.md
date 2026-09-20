# Station Management System — Documentation des travaux du 14 août 2026

## 1. Objectif de la séance

L’objectif était de commencer le frontend Angular du projet et de le connecter au backend Spring Boot existant.

À la fin de la séance, l’application permet de :

- afficher une page de connexion ;
- envoyer les identifiants au backend ;
- recevoir et conserver un JWT ;
- rediriger l’utilisateur vers un tableau de bord ;
- empêcher l’accès au tableau de bord sans token valide ;
- ajouter automatiquement le JWT aux requêtes protégées ;
- récupérer les stations créées par l’administrateur connecté ;
- afficher les stations dans des cartes responsives ;
- se déconnecter et supprimer les informations d’authentification.

## 2. Organisation générale du projet

Le dépôt contient maintenant deux applications séparées :

```text
station-management/
├── backend/       # API Spring Boot et base PostgreSQL
├── frontend/      # Application Angular
└── docs/          # Documentation commune du projet
```

Cette séparation facilite la maintenance, les tests, la création des images Docker et le déploiement futur.

## 3. Architecture du frontend

Le frontend utilise Angular 20 avec les composants standalone, le routage, SCSS, le mode strict TypeScript et sans SSR.

```text
frontend/src/app/
├── core/
│   └── auth/
│       ├── auth.guard.ts
│       ├── auth.interceptor.ts
│       └── token-storage.ts
├── features/
│   ├── auth/
│   │   ├── login/
│   │   ├── models/
│   │   └── services/
│   ├── dashboard/
│   │   └── pages/dashboard/
│   └── stations/
│       ├── models/
│       └── services/
├── app.config.ts
└── app.routes.ts
```

### Principe de cette architecture

- `core` contient les mécanismes globaux utilisés dans toute l’application, comme l’authentification.
- `features` contient les fonctionnalités métier indépendantes.
- `models` décrit la forme des données échangées avec le backend.
- `services` centralise les appels HTTP.
- `pages` contient les composants associés à une route complète.

Cette organisation évite de mélanger l’interface, les appels réseau et les règles de navigation.

## 4. Connexion Angular vers Spring Boot avec un proxy

Le fichier `frontend/proxy.conf.json` redirige les requêtes commençant par `/api` vers le backend :

```text
Navigateur → http://localhost:4200/api/...
Proxy Angular → http://localhost:8080/api/...
```

Le script de démarrage utilise ce proxy :

```powershell
npm.cmd start
```

### Pourquoi utiliser un proxy en développement ?

- le frontend utilise des URL simples comme `/api/auth/login` ;
- l’adresse du backend n’est pas répétée dans chaque service ;
- il limite les problèmes CORS pendant le développement ;
- la configuration de production pourra être différente sans réécrire les composants.

Le proxy Angular est uniquement un outil de développement. En production, un reverse proxy ou l’hébergeur devra assurer ce routage.

## 5. Authentification JWT

### 5.1 Envoi des identifiants

La page de connexion utilise un formulaire réactif Angular. Elle vérifie notamment que :

- le nom d’utilisateur est obligatoire ;
- le mot de passe est obligatoire ;
- le mot de passe contient au moins huit caractères.

Le service d’authentification envoie ensuite :

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}
```

Le backend retourne un objet de la forme :

```json
{
  "accessToken": "jwt...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "mustChangePassword": false
}
```

Le frontend ne doit jamais afficher le JWT dans la console.

### 5.2 Stockage du token

`TokenStorageService` enregistre deux valeurs dans `sessionStorage` :

- `access_token` : le JWT reçu ;
- `access_token_expiration` : la date d’expiration calculée.

Ses responsabilités sont :

- enregistrer un token ;
- retourner uniquement un token encore valide ;
- détecter et supprimer un token expiré ;
- vider les données lors de la déconnexion.

`sessionStorage` est propre à l’onglet et disparaît lorsque celui-ci est fermé.

### Limite de sécurité actuelle

Un token conservé dans `sessionStorage` peut être lu par du JavaScript exécuté dans la page. Une faille XSS pourrait donc l’exposer.

Ce choix est acceptable pour apprendre et pour la version actuelle du projet. Avant la production, il faudra étudier une migration vers des cookies `HttpOnly`, `Secure` et `SameSite`. Cette migration exigera également une stratégie CSRF et des adaptations côté backend.

## 6. Protection des routes avec `authGuard`

La route `/dashboard` utilise un garde Angular :

```text
Demande d’accès à /dashboard
        ↓
Le token existe-t-il et est-il encore valide ?
        ├── Oui → affichage du dashboard
        └── Non → redirection vers /login
```

Le garde améliore l’expérience utilisateur, mais il ne remplace jamais Spring Security.

Un utilisateur peut modifier le JavaScript exécuté dans son navigateur. Le backend doit donc toujours vérifier le JWT, les rôles et le périmètre station avant de retourner des données.

## 7. Ajout automatique du JWT avec l’intercepteur

`authInterceptor` intercepte les requêtes HTTP Angular destinées à `/api/...`.

Lorsqu’un token valide existe, il clone la requête et ajoute :

```http
Authorization: Bearer <token>
```

Workflow :

```text
Composant
   ↓
Service Angular
   ↓
Intercepteur JWT
   ↓ ajoute Authorization: Bearer ...
Proxy Angular
   ↓
Spring Security
   ↓
Contrôleur et service métier
```

L’intercepteur évite de recopier le même code d’authentification dans chaque service. Il n’envoie pas le JWT pour les URL ne commençant pas par `/api/`.

L’intercepteur a été enregistré globalement dans `app.config.ts` avec `withInterceptors`.

## 8. Chargement des stations

### 8.1 Modèle TypeScript

Le modèle `Station` correspond à `StationResponseDTO` du backend :

```text
Station
├── id
├── code
├── name
├── address
│   ├── street
│   ├── city
│   └── country
├── tankCount
├── pumpCount
├── userCount
└── createdByUserId
```

`createdByUserId` accepte `null` pour rester compatible avec d’anciennes données qui pourraient ne pas avoir de créateur renseigné.

### 8.2 Service des stations

`StationService.findAll()` appelle :

```http
GET /api/stations
```

Il retourne un `Observable<Station[]>`. Un Observable représente ici une réponse asynchrone à laquelle le composant s’abonne.

L’endpoint est réservé au rôle `ADMIN`. Le backend doit retourner uniquement les stations créées par l’administrateur connecté grâce à la propriété `createdBy` et à la logique du service métier.

### 8.3 États gérés par le dashboard

Le dashboard distingue quatre situations :

1. chargement en cours ;
2. erreur HTTP ;
3. liste vide ;
4. liste de stations disponible.

Le template utilise les blocs Angular `@if`, `@else` et `@for`. `track station.id` permet à Angular de suivre efficacement chaque carte lors d’une mise à jour de la liste.

## 9. Interface visuelle

L’identité visuelle reprend la référence choisie :

- bleu marine pour les titres et les informations importantes ;
- orange corail pour les actions et les accents ;
- fond clair ;
- cartes blanches avec ombres légères ;
- coins arrondis ;
- grille responsive ;
- animations discrètes au survol.

Les variables globales sont définies dans `frontend/src/styles.scss`. Leur réutilisation garantit une interface cohérente et facilite un futur changement de thème.

Le dashboard s’adapte aux petits écrans. Les cartes changent automatiquement de nombre de colonnes et le bouton de déconnexion occupe toute la largeur sur mobile.

## 10. Déconnexion

La méthode de déconnexion :

1. supprime le token et son expiration de `sessionStorage` ;
2. redirige vers `/login` ;
3. laisse le garde empêcher un nouvel accès direct à `/dashboard`.

Il s’agit actuellement d’une déconnexion locale. Le JWT déjà émis reste techniquement valide jusqu’à son expiration si quelqu’un en possède une copie. Une révocation serveur pourra être ajoutée plus tard si le niveau de sécurité l’exige.

## 11. Workflow fonctionnel complet

```text
1. L’utilisateur ouvre /login
2. Il remplit le formulaire
3. Angular appelle POST /api/auth/login
4. Spring Boot vérifie les identifiants
5. Le backend retourne le JWT et sa durée de validité
6. Angular stocke le JWT dans sessionStorage
7. Angular redirige vers /dashboard
8. authGuard autorise la navigation
9. Dashboard appelle GET /api/stations
10. authInterceptor ajoute le JWT
11. Spring Security authentifie l’utilisateur et vérifie ADMIN
12. Le backend retourne seulement les stations autorisées
13. Angular affiche les stations
14. La déconnexion supprime le token et retourne vers /login
```

## 12. Différence entre sécurité frontend et backend

### Frontend

- masque ou affiche des pages et des actions ;
- redirige les utilisateurs ;
- améliore l’expérience utilisateur ;
- ajoute le token aux requêtes.

### Backend

- authentifie réellement l’utilisateur ;
- contrôle les rôles ;
- contrôle l’appartenance à une station ;
- limite un administrateur aux stations qu’il a créées ;
- retourne `401` pour un utilisateur non authentifié ;
- retourne `403` pour un utilisateur authentifié mais non autorisé.

La sécurité backend reste toujours l’autorité finale.

## 13. Vérifications réalisées

Les vérifications suivantes ont été réalisées pendant la séance :

- backend Java actif sur le port `8080` ;
- frontend Angular actif sur le port `4200` ;
- proxy Angular fonctionnel ;
- connexion via `/api/auth/login` fonctionnelle ;
- réception d’un JWT ;
- compilation Angular de production réussie ;
- création et compilation du garde ;
- création et compilation de l’intercepteur ;
- accès au dashboard après connexion ;
- protection du dashboard sans token ;
- chargement des stations ;
- suppression du token lors de la déconnexion.

### Avertissement connu

La compilation signale que `login.scss` dépasse le budget CSS configuré de 789 octets. Cet avertissement ne bloque pas la compilation, mais le style devra être optimisé ou le budget ajusté après analyse.

## 14. Tests manuels à refaire avant un commit

### Connexion valide

- saisir des identifiants valides ;
- vérifier la redirection vers `/dashboard` ;
- vérifier la présence du token et de son expiration dans `sessionStorage`.

### Connexion invalide

- saisir un mauvais mot de passe ;
- vérifier que l’utilisateur reste sur `/login` ;
- vérifier l’affichage du message d’erreur ;
- vérifier qu’aucun token n’est créé.

### Route protégée

- supprimer le contenu de `sessionStorage` ;
- ouvrir directement `/dashboard` ;
- vérifier la redirection vers `/login`.

### Requête protégée

- se connecter comme administrateur ;
- ouvrir l’onglet Network des outils du navigateur ;
- vérifier que `GET /api/stations` retourne `200` ;
- vérifier la présence de l’en-tête `Authorization: Bearer ...` ;
- vérifier que le token complet n’est jamais écrit dans la console.

### Autorisations

- tester `GET /api/stations` avec un administrateur ;
- tester avec un opérateur ou un caissier et attendre `403` ;
- vérifier qu’un administrateur ne reçoit que les stations qu’il a créées.

### Déconnexion

- cliquer sur le bouton de déconnexion ;
- vérifier la suppression des deux valeurs de `sessionStorage` ;
- vérifier le retour vers `/login` ;
- vérifier que `/dashboard` redevient inaccessible.

### Responsive

- tester le dashboard en largeur ordinateur ;
- tester une largeur inférieure à 700 px ;
- vérifier la lisibilité des cartes et du bouton de déconnexion.

## 15. Fichiers principaux créés ou modifiés

- `frontend/proxy.conf.json`
- `frontend/src/styles.scss`
- `frontend/src/app/app.config.ts`
- `frontend/src/app/app.routes.ts`
- `frontend/src/app/core/auth/token-storage.ts`
- `frontend/src/app/core/auth/auth.guard.ts`
- `frontend/src/app/core/auth/auth.interceptor.ts`
- `frontend/src/app/features/auth/models/login-request.model.ts`
- `frontend/src/app/features/auth/models/login-response.model.ts`
- `frontend/src/app/features/auth/services/auth.ts`
- `frontend/src/app/features/auth/login/login.ts`
- `frontend/src/app/features/auth/login/login.html`
- `frontend/src/app/features/auth/login/login.scss`
- `frontend/src/app/features/dashboard/pages/dashboard/dashboard.ts`
- `frontend/src/app/features/dashboard/pages/dashboard/dashboard.html`
- `frontend/src/app/features/dashboard/pages/dashboard/dashboard.scss`
- `frontend/src/app/features/stations/models/station.model.ts`
- `frontend/src/app/features/stations/services/station.service.ts`

## 16. Prochaines étapes recommandées

Priorité immédiate :

1. nettoyer la mise en forme des fichiers TypeScript et des routes ;
2. corriger les éventuels problèmes d’encodage des textes français ;
3. retirer les `console.log` temporaires ;
4. gérer globalement les réponses `401` dans l’intercepteur ;
5. créer un layout authentifié avec barre supérieure et navigation latérale ;
6. créer la page de détail d’une station ;
7. ajouter la création et la modification d’une station pour `ADMIN` ;
8. afficher les pompes et buses avec leurs statuts ;
9. conditionner les actions visibles selon le rôle ;
10. ajouter les tests unitaires Angular et les tests end-to-end.

Avant la production :

- choisir définitivement entre JWT dans le navigateur et cookies `HttpOnly` ;
- configurer HTTPS ;
- définir les variables d’environnement ;
- limiter correctement CORS ;
- mettre en place une Content Security Policy ;
- ajouter la journalisation et la surveillance des erreurs ;
- construire les images Docker du frontend et du backend ;
- créer une pipeline CI/CD avec compilation, tests et analyse de sécurité.

## 17. Résultat de la séance

Le projet possède désormais une première chaîne frontend complète et fonctionnelle : authentification, conservation temporaire du JWT, navigation protégée, requête sécurisée vers Spring Boot, affichage des stations et déconnexion.

Cette base peut maintenant être étendue progressivement vers les modules Station, Pump, Nozzle, Grade et Tank, tout en conservant la séparation des responsabilités mise en place aujourd’hui.
