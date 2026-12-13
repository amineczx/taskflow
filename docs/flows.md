# Principaux scénarios

## Connexion et rafraîchissement

```mermaid
sequenceDiagram
    participant N as Navigateur
    participant A as API
    participant B as Base
    N->>A: POST /api/auth/login
    A->>B: utilisateur par e-mail
    A->>A: BCrypt (sur une empreinte factice si l'e-mail est inconnu)
    A->>B: enregistre le SHA-256 du jeton de rafraîchissement
    A-->>N: accessToken (15 min), refreshToken (7 jours)
    Note over N,A: 15 minutes plus tard
    N->>A: requête avec un jeton expiré
    A-->>N: 401
    N->>A: POST /api/auth/refresh (un seul pour toutes les requêtes en attente)
    A->>B: révoque l'ancien (ROTATED), enregistre le nouveau
    A-->>N: nouvelle paire de jetons
    N->>A: rejoue les requêtes
    Note over A,B: un jeton ROTATED rejoué révèle un vol : toutes les sessions sont révoquées
```

## Invitation

```mermaid
sequenceDiagram
    actor Ad as Administrateur
    participant A as API
    participant B as Base
    actor I as Personne invitée
    Ad->>A: POST /api/workspaces/{id}/invitations (e-mail, rôle)
    A->>B: invitation PENDING, jeton haché, 7 jours
    A-->>Ad: jeton (une seule fois)
    Ad->>I: transmet le lien /invitations/{jeton}
    I->>A: GET /api/invitations/{jeton}
    A-->>I: espace, rôle, expiration
    I->>A: POST /api/invitations/{jeton}/accept (connectée avec l'e-mail invité)
    A->>B: ajoute le membre, invitation ACCEPTED
    A-->>I: workspaceId
```

## Déplacement d'une carte diffusé en temps réel

```mermaid
sequenceDiagram
    actor Al as Alice
    actor Bo as Bruno
    participant A as API
    participant B as Base
    Bo->>A: CONNECT (JWT) puis SUBSCRIBE /topic/boards/7
    A->>A: vérifie le jeton et l'accès au tableau
    Al->>Al: dépose la carte (affichage immédiat)
    Al->>A: PUT /api/cards/42/position {listId, afterCardId}
    A->>B: nouvelle position et activité, même transaction
    B-->>A: commit
    A-->>Al: 200
    A-->>Bo: CARD_MOVED sur /topic/boards/7
    Bo->>A: GET /api/boards/7
    A-->>Bo: tableau à jour
```

## Conflit de version

```mermaid
sequenceDiagram
    actor Al as Alice
    actor Bo as Bruno
    participant A as API
    Al->>A: GET /api/cards/42
    A-->>Al: version 3
    Bo->>A: GET /api/cards/42
    A-->>Bo: version 3
    Al->>A: PUT /api/cards/42 (version 3)
    A-->>Al: 200, version 4
    Bo->>A: PUT /api/cards/42 (version 3)
    A-->>Bo: 409 avec la carte actuelle dans "current"
    Bo->>Bo: affiche un message et la version 4
```
