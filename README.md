# TaskFlow

[![Backend CI](https://github.com/amineczx/taskflow/actions/workflows/backend.yml/badge.svg)](https://github.com/amineczx/taskflow/actions/workflows/backend.yml)
[![Frontend CI](https://github.com/amineczx/taskflow/actions/workflows/frontend.yml/badge.svg)](https://github.com/amineczx/taskflow/actions/workflows/frontend.yml)
[![Release](https://github.com/amineczx/taskflow/actions/workflows/release.yml/badge.svg)](https://github.com/amineczx/taskflow/actions/workflows/release.yml)

**Organiser le travail d'une équipe, à plusieurs et en direct.** TaskFlow est une application web
complète (Angular + Spring Boot) de gestion de tâches en tableaux Kanban : on glisse les cartes d'une
colonne à l'autre, et les autres membres voient le changement sans recharger la page.

![Tableau Kanban avec ses colonnes et ses cartes](docs/screenshots/board.png)

**Sommaire :** [Fonctionnalités](#fonctionnalités) · [Galerie](#galerie) · [Architecture](#architecture) ·
[Technologies](#technologies) · [Cloner et lancer le projet](#cloner-et-lancer-le-projet) ·
[Tests](#tests) · [API](#api) · [Configuration](#configuration) · [Sécurité](#sécurité) ·
[Déploiement](#déploiement)

## Fonctionnalités

| Domaine | Ce que propose l'application |
|---|---|
| **Tableaux Kanban** | Colonnes et cartes en glisser-déposer à la souris, au doigt ou au clavier (`Alt` + flèches), ajout rapide, filtres par titre, responsable, étiquette et échéance, recherche dans les titres et descriptions. |
| **Cartes** | Description, responsable, échéance, étiquettes, checklist avec progression, archivage et historique. |
| **Temps réel** | Changements diffusés en WebSocket à tous ceux qui regardent le tableau, liste des membres connectés, reconnexion automatique. |
| **Conflits** | Deux personnes modifient la même carte : la seconde est prévenue et voit la version à jour, rien n'est écrasé en silence. |
| **Discussion** | Commentaires avec mentions `@nom`, modifiables par leur auteur. |
| **Notifications** | Assignation, mention et échéance à moins de 24 h, avec compteur en direct. |
| **Espaces et rôles** | Invitation par lien (7 jours), quatre rôles (propriétaire, administrateur, membre, lecteur), transfert de propriété. |
| **Comptes** | Inscription, connexion, changement de nom ou de mot de passe, suppression du compte. |

L'interface est en français, avec un thème clair ou sombre et un affichage adapté au mobile.

## Galerie

**Tableau Kanban.** Étiquettes, échéances, progression des checklists et membres connectés se lisent
d'un coup d'œil.

![Tableau Kanban](docs/screenshots/board.png)

**Détail d'une carte.** Tout ce qui concerne une tâche au même endroit, des étiquettes aux
commentaires.

![Modale de détail d'une carte](docs/screenshots/card.png)

**Temps réel.** Deux sessions côte à côte : la carte déplacée d'un côté bouge de l'autre.

![Deux navigateurs synchronisés](docs/screenshots/realtime.png)

**Accueil.** Les espaces et les tableaux récemment modifiés.

![Page d'accueil](docs/screenshots/home.png)

**Membres et rôles.** Les membres d'un espace et leur rôle ; les invitations ont leur propre onglet.

![Gestion des membres d'un espace](docs/screenshots/members.png)

**Notifications.** La cloche rassemble assignations, mentions et échéances.

![Liste des notifications](docs/screenshots/notifications.png)

**Thème sombre et mobile.**

![Tableau en thème sombre](docs/screenshots/dark.png)

<img src="docs/screenshots/mobile.png" alt="Tableau sur mobile" width="320">

**Connexion.** Un bouton ouvre directement le compte de démonstration.

![Page de connexion](docs/screenshots/login.png)

## Architecture

```mermaid
flowchart LR
    nav["Navigateur<br/>SPA Angular"] --> nginx["nginx<br/>fichiers statiques<br/>proxy /api et /ws"]
    nginx -- "REST + JWT" --> api
    nginx -- "WebSocket STOMP" --> api
    subgraph api["API Spring Boot"]
        direction TB
        sec["Sécurité<br/>CORS · limite de connexion · JWT"] --> ctrl["Contrôleurs"]
        ctrl --> svc["Services<br/>droits · transactions"] --> repo["Spring Data JPA"]
        svc -- "événement après commit" --> rt["Diffusion STOMP"]
    end
    repo --> db[("PostgreSQL 16<br/>Flyway")]
```

| Dossier | Contenu |
|---|---|
| `backend/` | API organisée par fonctionnalité (`auth`, `user`, `workspace`, `member`, `board`, `list`, `card`, `label`, `checklist`, `comment`, `activity`, `notification`, `search`, `realtime`, `common`) |
| `frontend/src/app/core/` | session, appels à l'API, temps réel, notifications, mise en page |
| `frontend/src/app/features/` | pages, chargées à la demande |
| `frontend/src/app/shared/` | composants et utilitaires réutilisables |
| `frontend/e2e/` | tests de bout en bout |
| `docs/` | [architecture détaillée](docs/architecture.md), [diagrammes de séquence](docs/flows.md), [requêtes d'exemple](docs/api.http), captures |

## Technologies

| Couche | Technologies | Rôle dans le projet |
|---|---|---|
| Interface | Angular 22 (composants autonomes, signals, sans zone.js), Angular CDK, RxJS, TypeScript strict | Pages, formulaires, glisser-déposer, état du tableau |
| Temps réel | STOMP sur WebSocket (Spring, `@stomp/rx-stomp`) | Diffusion des changements, présence, notifications |
| Présentation | SCSS, variables CSS | Thèmes clair et sombre, responsive, sans bibliothèque de composants |
| API | Java 21, Spring Boot 3.5 (Web, Validation, Actuator) | Points d'accès REST, validation, santé |
| Sécurité | Spring Security, OAuth2 Resource Server (JWT), BCrypt | Authentification, rôles, limite de connexion |
| Données | Spring Data JPA, MapStruct, Lombok | Persistance et conversion en DTO |
| Base | PostgreSQL 16, Flyway | Stockage et schéma versionné |
| Documentation d'API | springdoc-openapi (Swagger UI) | Exploration et essai des points d'accès |
| Tests back-end | JUnit 5, Mockito, MockMvc, Testcontainers | Tests sur un vrai PostgreSQL |
| Tests front-end | Vitest, Playwright, ESLint | Tests unitaires, parcours complets, qualité du code |
| Livraison | Docker (images multi-étapes), nginx non privilégié, Docker Compose, GitHub Actions, ghcr.io | Exécution locale, intégration continue et publication |

## Cloner et lancer le projet

### 1. Récupérer le code

```bash
git clone https://github.com/amineczx/taskflow.git
cd taskflow
cp .env.example .env
```

Le fichier `.env` n'est pas versionné. Ses valeurs d'exemple sont publiques : remplacez au moins
`POSTGRES_PASSWORD` et `JWT_SECRET` (`openssl rand -base64 48`) avant le premier démarrage.

### 2a. Avec Docker Compose (recommandé)

Prérequis : Docker avec Docker Compose v2.

```bash
docker compose up -d --build
```

- Application : <http://localhost:4200>
- Swagger UI : <http://localhost:8080/swagger-ui.html>
- pgAdmin (facultatif) : `docker compose --profile tools up -d`, puis <http://localhost:5050>

Arrêt : `docker compose down` (les données sont conservées).

### 2b. En local, pour développer

Prérequis : Java 21, Node.js 24 et Docker (pour la base).

```bash
docker compose up -d postgres      # base de données seule, sur le port 5433

cd backend
./mvnw spring-boot:run             # API sur http://localhost:8080, lit ../.env
```

Dans un second terminal :

```bash
cd frontend
npm ci
npm start                          # http://localhost:4200, /api et /ws redirigés vers l'API
```

### Comptes de démonstration

| Compte | E-mail | Mot de passe | Rôle dans « Studio Atlas » |
|---|---|---|---|
| demo | `demo@taskflow.dev` | `demo1234` | propriétaire |
| sara | `sara@taskflow.dev` | `demo1234` | membre |

Ils sont créés avec deux tableaux remplis, sur une base vide, par le profil `dev` (celui de Docker
Compose). Pour voir le temps réel, ouvrez le même tableau avec les deux comptes, dans deux navigateurs.
Sur une instance contenant de vraies données, mettez `DEMO_DATA=false`.

## Tests

```bash
cd backend
./mvnw verify                      # tests unitaires et d'intégration (Docker requis)

cd ../frontend
npm ci
npm run lint
npm test                           # tests unitaires
npx playwright install chromium    # une seule fois
npm run e2e                        # tests de bout en bout, API démarrée
```

Les tests de bout en bout créent plusieurs comptes à la suite : relevez la limite de connexion
(`LOGIN_MAX_ATTEMPTS=1000` dans `.env`). Pour les jouer contre la stack Docker :
`E2E_BASE_URL=http://localhost:4200 npm run e2e`.

Ils couvrent notamment les droits de chaque rôle, la rotation des jetons, le conflit de version et la
diffusion WebSocket côté serveur ; la session, les gardes et l'état du tableau côté client ; puis, de
bout en bout, l'inscription, le glisser-déposer et la synchronisation entre deux navigateurs.

À chaque push, GitHub Actions lance les tests du back-end, le lint, les tests unitaires et le build du
front-end, puis les tests Playwright sur la stack Docker Compose complète. Un tag `v*` publie les images
`ghcr.io/amineczx/taskflow-backend` et `ghcr.io/amineczx/taskflow-frontend` et crée la release GitHub.

## API

| Domaine | Points d'accès | Accès |
|---|---|---|
| Authentification | `POST /api/auth/register`, `/login`, `/refresh`, `/logout`, `GET /api/auth/me` | public / utilisateur |
| Profil | `PATCH`, `DELETE /api/users/me`, `PUT /api/users/me/password` | utilisateur |
| Espaces | `/api/workspaces`, `/{id}/transfer`, `/{id}/members` | selon le rôle |
| Invitations | `/api/workspaces/{id}/invitations`, `GET /api/invitations/{token}`, `POST .../accept` | admin / public / invité |
| Tableaux | `/api/workspaces/{id}/boards`, `/api/boards/{id}`, `/archive`, `/restore`, `GET /api/boards/recent` | membre / admin |
| Colonnes | `POST /api/boards/{id}/lists`, `/api/lists/{id}`, `PUT .../position` | admin |
| Cartes | `POST /api/lists/{id}/cards`, `/api/cards/{id}`, `/position`, `/archive`, `/labels/{labelId}` | membre |
| Étiquettes, checklist, commentaires | `/api/labels`, `/api/checklist`, `/api/comments` | admin / membre / auteur |
| Recherche et activité | `GET /api/boards/{id}/cards`, `/activities`, `GET /api/cards/{id}/activities` | membre ou lecteur |
| Notifications | `GET /api/notifications`, `/unread-count`, `POST /{id}/read`, `/read-all` | destinataire |

Les listes sont paginées (`page`, `size` jusqu'à 50, `sort` limité à une liste autorisée). Les erreurs
suivent la [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807), avec un tableau `errors` de
`{field, message}` pour les erreurs de validation.

**WebSocket** (`/ws`, STOMP, en-tête `Authorization: Bearer …` sur `CONNECT`) :

| Destination | Contenu |
|---|---|
| `/topic/boards/{id}` | un événement par modification du tableau |
| `/topic/boards/{id}/presence` | les membres qui regardent le tableau |
| `/user/queue/notifications` | les notifications de l'utilisateur |

## Configuration

| Variable | Rôle | Défaut |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | base de données | `taskflow`, `taskflow`, à définir |
| `DB_HOST`, `DB_PORT`, `POSTGRES_PORT` | adresse de la base ; port publié par Compose | `localhost`, `5433` |
| `JWT_SECRET` | clé de signature HS256, 32 caractères au moins | à définir |
| `CORS_ALLOWED_ORIGINS` | origines autorisées, séparées par des virgules | `http://localhost:4200` |
| `LOGIN_MAX_ATTEMPTS` | tentatives de connexion par minute et par IP | `5` |
| `DEMO_DATA` | création des données de démonstration | `true` en profil `dev` |
| `FRONTEND_PORT`, `BACKEND_PORT`, `PGADMIN_PORT` | ports publiés par Compose | `4200`, `8080`, `5050` |

## Sécurité

- Mots de passe hachés avec BCrypt. Un e-mail inconnu coûte le même temps qu'un mauvais mot de passe,
  pour ne pas révéler quels comptes existent ; 5 essais par minute et par IP, puis `429`.
- Jeton d'accès de 15 minutes et jeton de rafraîchissement de 7 jours, stocké **haché** et remplacé à
  chaque usage. Rejouer un ancien jeton révoque toutes les sessions.
- Droits vérifiés côté serveur, en REST comme à l'abonnement WebSocket. Un non-membre reçoit `404`,
  pour ne pas confirmer qu'un espace existe.
- Une invitation n'est acceptée que par le compte dont l'e-mail a été invité ; son jeton est haché.
- Aucun secret dans le code ; les erreurs ne contiennent jamais de trace d'exécution.

**Limites assumées.** La session est conservée dans `localStorage` : c'est simple et sans CSRF, mais un
script injecté pourrait la lire (un cookie `HttpOnly` avec protection CSRF serait l'étape suivante).
La limite de connexion et le courtier WebSocket vivent en mémoire : ils supposent une seule instance de
l'API (Redis et un courtier externe pour passer à plusieurs). Aucun e-mail n'est envoyé : le lien
d'invitation est transmis à la main.

## Déploiement

`render.yaml` décrit une démonstration sur [Render](https://render.com) : PostgreSQL, API et front.

1. Dans Render : **New → Blueprint**, puis choisir ce dépôt.
2. Renseigner `CORS_ALLOWED_ORIGINS` avec l'adresse du front, et `BACKEND_URL` avec celle de l'API
   (sans `/` final).

Avec l'offre gratuite, les services s'endorment après une période d'inactivité et la base a une durée de
vie limitée.
