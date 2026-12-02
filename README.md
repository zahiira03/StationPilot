# StationPilot — Fuel Station Management System


## Présentation

StationPilot est une application web full-stack dédiée à la
gestion et à la supervision des stations-service.

Elle centralise les opérations quotidiennes d'une station :
distribution de carburant, gestion des stocks, approvisionnement,
ventes en boutique et administration des utilisateurs.

Ce projet a été réalisé dans le cadre d'un Projet de Fin
d'Année (PFA) à l'ENSA d'Agadir
## Fonctionnalités principales

### Administration
- Gestion des stations-service.
- Gestion des pompes et des pistolets.
- Configuration des types de carburant.
- Gestion des utilisateurs et des rôles.
- Gestion des fournisseurs et des approvisionnements.

### Gestion du carburant
- Suivi des niveaux des cuves.
- Enregistrement des distributions de carburant.
- Suivi des transactions.
- Gestion des mouvements de stock.
- Alertes de seuil de carburant.

### Gestion commerciale
- Gestion des ventes de carburant.
- Gestion des ventes en boutique.
- Gestion des opérations de caisse.
- Suivi des transactions commerciales.

### Sécurité
- Authentification avec JWT.
- Gestion des access tokens et refresh tokens.
- Contrôle d'accès basé sur les rôles (RBAC).
- Protection des endpoints de l'API REST.
- Journalisation des opérations sensibles.

## Stack technique

| Couche | Technologies |
|--------|-------------|
| Backend | Java 21, Spring Boot |
| Frontend | Angular, TypeScript |
| Base de données | PostgreSQL |
| Persistance | Spring Data JPA, Hibernate |
| Sécurité | Spring Security, JWT RSA |
| Migrations | Flyway |
| API | REST |
| Gestion des médias | Cloudinary |
| Versionnement | Git, GitHub |

## Architecture

L'application repose sur une architecture client-serveur
séparant l'interface utilisateur, la logique métier
et la persistance des données.

    Angular Frontend
           |
           | HTTP / REST / JSON
           |
    Spring Boot Backend
           |
           | Spring Data JPA
           |
       PostgreSQL

Le backend s'appuie sur une séparation des responsabilités
entre les contrôleurs REST, les services métier,
les repositories, les entités et les DTO.

## Rôles utilisateurs

| Rôle | Responsabilités |
|------|----------------|
| ADMIN | Administration et supervision de la station |
| OPERATOR | Distribution de carburant et opérations de terrain |
| CASHIER | Gestion des ventes et opérations de caisse |

## Prérequis

- Java 21
- Maven
- Node.js et npm
- PostgreSQL
- Angular CLI
- Git

## Compétences mobilisées

- Analyse et modélisation des besoins métier.
- Conception de bases de données relationnelles.
- Développement d'API REST sécurisées.
- Développement d'interfaces Angular.
- Authentification et gestion des autorisations.
- Intégration frontend/backend.
- Gestion des transactions et des règles métier.
- Collaboration et versionnement avec Git.

## Contexte académique

- Établissement : ENSA Agadir
- Filière : Développement Logiciel et Applicatif
- Période : Juillet – Août 2026
- Type : Projet de Fin d'Année (PFA)

## Auteurs

- Zahira MEZZI

## Contact

[LinkedIn](https://www.linkedin.com/in/zahira-mezzi)
