# Architecture

## Couches du back-end

Le code est rangé par fonctionnalité (`com.amine.taskflow.card`, `.board`, `.member`…) ; chaque
dossier contient ses couches.

```mermaid
flowchart TB
    subgraph web["Entrée"]
        filtres["Filtres Spring Security<br/>CORS, limite de connexion, JWT"]
        rest["Contrôleurs REST<br/>validation des DTO"]
        stomp["Intercepteur STOMP<br/>JWT et droits à l'abonnement"]
    end
    subgraph metier["Métier"]
        acces["WorkspaceAccess / BoardAccess<br/>une seule porte pour les droits"]
        services["Services<br/>une transaction par cas d'usage"]
        evenements["Événements applicatifs"]
    end
    subgraph donnees["Données"]
        jpa["Entités et dépôts JPA"]
        pg[("PostgreSQL")]
    end
    filtres --> rest --> services
    stomp --> acces
    services --> acces
    services --> jpa --> pg
    services --> evenements
    evenements -- "même transaction" --> journal["Activité, notifications"]
    journal --> jpa
    evenements -- "après commit" --> diffusion["Diffusion WebSocket"]
```

Choix principaux :

- **Droits centralisés.** Tout service passe par `WorkspaceAccess` ou `BoardAccess` avant d'agir ;
  les rôles sont ordonnés (`VIEWER < MEMBER < ADMIN < OWNER`).
- **Événements.** Un service publie ce qui s'est passé sans connaître le journal ni le WebSocket. Le
  journal est écrit dans la même transaction (tout ou rien) ; la diffusion attend le commit, pour ne
  jamais annoncer un changement annulé.
- **Positions décimales.** Déplacer une carte lui donne le milieu de ses deux voisines : une seule ligne
  est modifiée. La colonne n'est renumérotée que si la précision est épuisée.
- **Verrou optimiste.** `cards.version` protège le contenu d'une carte. Un déplacement ou une étiquette
  ne la change pas, pour ne pas faire échouer la saisie en cours d'un collègue.
- **Erreurs.** Un seul `@RestControllerAdvice` produit des `ProblemDetail` (RFC 7807).

## Front-end

- Des services (`core/api`) font les appels HTTP ; les composants n'en font aucun.
- `AuthService` partage un seul rafraîchissement entre les requêtes simultanées, et entre les onglets
  (Web Locks) : avec la rotation des jetons, deux rafraîchissements concurrents fermeraient la session.
- `BoardStore` détient l'état du tableau affiché. Un événement reçu déclenche un rechargement regroupé :
  le serveur reste la seule source de vérité, sans logique de fusion à maintenir côté client.

## Modèle de données

```mermaid
erDiagram
    users ||--o{ refresh_tokens : possede
    users ||--o{ workspace_members : rejoint
    workspaces ||--o{ workspace_members : compte
    workspaces ||--o{ invitations : emet
    workspaces ||--o{ boards : contient
    boards ||--o{ board_lists : contient
    boards ||--o{ labels : definit
    boards ||--o{ activities : journalise
    board_lists ||--o{ cards : contient
    cards }o--o| users : "assignee a"
    cards ||--o{ card_labels : porte
    labels ||--o{ card_labels : marque
    cards ||--o{ checklist_items : detaille
    cards ||--o{ comments : recoit
    users |o--o{ comments : ecrit
    users |o--o{ activities : agit
    users ||--o{ notifications : recoit

    users {
        bigint id PK
        varchar email UK
        varchar username UK
        varchar password_hash
    }
    refresh_tokens {
        bigint id PK
        bigint user_id FK
        char token_hash UK
        timestamptz expires_at
        timestamptz revoked_at
        varchar revoked_reason
    }
    workspaces {
        bigint id PK
        varchar name
    }
    workspace_members {
        bigint id PK
        bigint workspace_id FK
        bigint user_id FK
        varchar role
    }
    invitations {
        bigint id PK
        bigint workspace_id FK
        varchar email
        char token_hash UK
        varchar role
        varchar status
        timestamptz expires_at
    }
    boards {
        bigint id PK
        bigint workspace_id FK
        varchar title
        char color
        boolean archived
    }
    board_lists {
        bigint id PK
        bigint board_id FK
        varchar title
        numeric position
    }
    cards {
        bigint id PK
        bigint list_id FK
        varchar title
        text description
        numeric position
        timestamptz due_date
        bigint assignee_id FK
        boolean archived
        bigint version
    }
    labels {
        bigint id PK
        bigint board_id FK
        varchar name
        char color
    }
    card_labels {
        bigint card_id PK
        bigint label_id PK
    }
    checklist_items {
        bigint id PK
        bigint card_id FK
        varchar text
        boolean done
        numeric position
    }
    comments {
        bigint id PK
        bigint card_id FK
        bigint author_id FK
        text content
        timestamptz edited_at
    }
    activities {
        bigint id PK
        bigint board_id FK
        bigint card_id FK
        bigint actor_id FK
        varchar type
        jsonb payload
    }
    notifications {
        bigint id PK
        bigint recipient_id FK
        varchar type
        jsonb payload
        boolean read
    }
```

Les contraintes (`NOT NULL`, `CHECK`, `ON DELETE`, unicité insensible à la casse) sont dans les
migrations Flyway (`backend/src/main/resources/db/migration`). Toutes les clés étrangères sont
indexées, ce qu'un test vérifie.
