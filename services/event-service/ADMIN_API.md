# Administration des événements

Cette extension ajoute des endpoints séparés du catalogue existant. Elle réutilise
`Event`, `EventRequest` et `EventRepo`, sans migration de schéma ni modification des
contrats du catalogue, des réservations ou des paiements.

## Accès et configuration

Les trois endpoints nécessitent un JWT signé par Keycloak, avec le rôle client
`ADMIN` dans `resource_access.ticketflow.roles`. Un rôle de realm ou un rôle d’un
autre client ne suffit pas. Une requête sans authentification reçoit `401` ; un
compte authentifié sans ce rôle reçoit `403`.

La gateway protège également `/event-service/api/admin/**`. La vérification est
répétée dans `event-service` pour protéger les appels directs au port `8082`.

Configuration par défaut, alignée sur le frontend et la gateway actuels :

```text
KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/master
KEYCLOAK_JWK_SET_URI=http://localhost:8080/realms/master/protocol/openid-connect/certs
```

`KEYCLOAK_JWK_SET_URI` est dérivée de l’issuer si elle n’est pas renseignée.
`ticketflow.security.client-id` permet de configurer le client attendu par le
service ; le client de la gateway et du frontend doit rester cohérent.

La découverte Eureka et le routage existants restent nécessaires pour les appels
par la gateway. L’accès direct est utile pour vérifier le service indépendamment.

## Endpoints

| Méthode | Service direct | Utilisation |
| --- | --- | --- |
| `GET` | `/api/admin/events` | Liste paginée de tous les statuts |
| `POST` | `/api/admin/events` | Création d’un brouillon |
| `POST` | `/api/admin/events/{id}/publish` | Publication d’un brouillon futur |

Base directe : `http://localhost:8082`.
Base par la gateway : `http://localhost:8081/event-service`.
Envoyer `Authorization: Bearer <access_token>`.

### Liste

`GET /api/admin/events?page=0&size=20&sort=date,asc`

La réponse est une page Spring contenant `content`, `number`, `totalElements` et
`totalPages`. La taille maximale est de 100. Les champs de tri acceptés sont
`id`, `title`, `date`, `venue`, `city`, `category`, `price`, `status`, `capacity`
et `bookedSeats`.

### Création

```json
{
  "title": "Concert de printemps",
  "summary": "Une soirée de musique à Casablanca.",
  "description": "Programme et présentation des artistes.",
  "date": "2027-05-15T20:00:00",
  "venue": "Théâtre municipal",
  "city": "Casablanca",
  "category": "Musique",
  "price": 150.00,
  "capacity": 200
}
```

Le contrat de date conserve le `LocalDateTime` existant : date et heure sans
offset, avec un fuseau du service cohérent avec l’exploitation des événements.
La date doit être future, la capacité strictement positive et le prix positif ou
nul avec deux décimales maximum. Les longueurs et champs obligatoires sont ceux
du `EventRequest` existant.

La réponse `201 Created` contient les champs ci-dessus ainsi que `id`,
`status: "DRAFT"`, `bookedSeats: 0` et `remainingSeats`. Le brouillon figure dans
la liste admin et reste absent de la liste du catalogue (`GET /api/events`).

### Publication

`POST /api/admin/events/{id}/publish`, sans corps obligatoire.

Un brouillon dont la date est encore future passe à `PUBLISHED` et est renvoyé
par le catalogue existant. La réponse `200` contient l’événement admin actualisé.
Une nouvelle publication d’un événement déjà publié ou dont la date est passée
renvoie `409`. Un identifiant absent renvoie `404`.

Les erreurs métier et de validation utilisent `application/problem+json`.
Une validation invalide renvoie `400`, avec `detail` et une propriété `errors`
associant les noms des champs à leurs messages.

## Vérification locale

Les tests locaux couvrent les droits, les validations, la pagination, les erreurs
et le parcours brouillon → publication → catalogue. À la demande du contributeur,
les nouveaux fichiers de test sont exclus du commit et du push.
