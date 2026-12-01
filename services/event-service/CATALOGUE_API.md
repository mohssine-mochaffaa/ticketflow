# Event Service - API Catalogue Public

## 📖 Aperçu

Le service Event expose maintenant un catalogue public paginé avec recherche et filtres avancés pour permettre aux utilisateurs de découvrir les événements disponibles.

## 🆕 Nouveaux Champs

L'entité `Event` inclut maintenant :
- **summary** : Résumé court de l'événement (500 caractères max)
- **category** : Catégorie de l'événement (Music, Sport, Culture, etc.)

## 🔍 Endpoint Principal : GET /api/events/catalog

### URL de Base
```
GET http://localhost:8082/api/events/catalog
```

### Paramètres de Requête

| Paramètre | Type | Obligatoire | Description |
|-----------|------|-------------|-------------|
| `search` | String | Non | Recherche textuelle dans le titre et résumé |
| `startDate` | Instant (ISO-8601) | Non | Date de début de période |
| `endDate` | Instant (ISO-8601) | Non | Date de fin de période |
| `location` | String | Non | Filtre géographique (ville/lieu) |
| `category` | String | Non | Filtre par catégorie |
| `page` | Integer | Non | Numéro de page (défaut: 0) |
| `size` | Integer | Non | Taille de page (défaut: 20) |
| `sort` | String | Non | Champ de tri (défaut: startsAt) |

### Format des Dates

Les dates utilisent le format ISO-8601 :
```
2027-07-15T18:00:00Z
```

### Exemples d'Utilisation

#### 1. Catalogue simple (sans filtres)
```http
GET /api/events/catalog
```

#### 2. Recherche textuelle
```http
GET /api/events/catalog?search=concert
```
Recherche dans les titres ET résumés des événements.

#### 3. Filtre temporel
```http
GET /api/events/catalog?startDate=2027-01-01T00:00:00Z&endDate=2027-12-31T23:59:59Z
```
Événements entre le 1er janvier et le 31 décembre 2027.

#### 4. Filtre géographique
```http
GET /api/events/catalog?location=Paris
```
Événements dont le lieu contient "Paris".

#### 5. Filtre par catégorie
```http
GET /api/events/catalog?category=Music
```
Uniquement les événements de musique.

#### 6. Pagination personnalisée
```http
GET /api/events/catalog?page=1&size=10
```
Page 2, avec 10 résultats par page.

#### 7. Tri personnalisé
```http
GET /api/events/catalog?sort=price,asc
```
Trier par prix croissant.

```http
GET /api/events/catalog?sort=startsAt,desc
```
Trier par date décroissante.

#### 8. Filtres combinés
```http
GET /api/events/catalog?search=festival&category=Music&location=Paris&startDate=2027-01-01T00:00:00Z&endDate=2027-12-31T23:59:59Z&page=0&size=20&sort=startsAt,asc
```

## 📄 Format de Réponse

### Structure de la Réponse Paginée

```json
{
  "content": [
    {
      "id": 1,
      "title": "Concert Rock Festival 2026",
      "summary": "Un festival de musique rock exceptionnel",
      "description": "Description complète de l'événement...",
      "venue": "Paris, France",
      "category": "Music",
      "startsAt": "2027-07-15T18:00:00Z",
      "price": 89.99,
      "capacity": 5000,
      "status": "PUBLISHED",
      "availability": "AVAILABLE",
      "createdAt": "2026-11-20T10:00:00Z"
    }
  ],
  "pageable": {
    "sort": {
      "sorted": true,
      "unsorted": false,
      "empty": false
    },
    "pageNumber": 0,
    "pageSize": 20,
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalPages": 5,
  "totalElements": 95,
  "last": false,
  "size": 20,
  "number": 0,
  "sort": {
    "sorted": true,
    "unsorted": false,
    "empty": false
  },
  "numberOfElements": 20,
  "first": true,
  "empty": false
}
```

### Champs Importants

- **content** : Tableau des événements de la page actuelle
- **totalPages** : Nombre total de pages
- **totalElements** : Nombre total d'événements correspondant aux critères
- **number** : Numéro de page actuelle (0-indexed)
- **size** : Taille de la page
- **first** / **last** : Booléens indiquant si c'est la première/dernière page

### Statut de Disponibilité

Le champ `availability` peut avoir 3 valeurs :

- **AVAILABLE** : Événement publié et disponible à la réservation
- **FULL** : Événement publié mais complet (toutes les places réservées)
- **CLOSED** : Événement fermé (plus de réservations possibles)

> **Note** : Pour le moment, la disponibilité est calculée uniquement sur le statut.
> L'intégration avec le booking-service pour connaître le nombre réel de places réservées sera ajoutée ultérieurement.

## 🔙 Endpoints Existants (Rétrocompatibilité)

Ces endpoints restent disponibles :

### GET /api/events
Liste simple sans pagination (ancien comportement).
```http
GET /api/events?venue=Paris
```

### GET /api/events/{id}
Détails d'un événement spécifique.
```http
GET /api/events/1
```

### POST /api/events
Création d'un événement (nouveau format avec summary et category).
```json
{
  "title": "Mon Événement",
  "summary": "Résumé court",
  "description": "Description complète",
  "venue": "Paris, France",
  "category": "Music",
  "startsAt": "2027-07-15T18:00:00Z",
  "price": 50.00,
  "capacity": 500
}
```

### PUT /api/events/{id}
Mise à jour d'un événement.

### POST /api/events/{id}/publish
Publication d'un événement (DRAFT → PUBLISHED).

### POST /api/events/{id}/close
Fermeture d'un événement (PUBLISHED → CLOSED).

## 🎯 Règles Métier

### Statuts des Événements

1. **DRAFT** : Événement créé mais non publié
   - Non visible dans le catalogue public
   - Modifiable sans restrictions

2. **PUBLISHED** : Événement publié
   - Visible dans le catalogue public (`/api/events/catalog`)
   - La capacité ne peut qu'augmenter (pas de réduction)

3. **CLOSED** : Événement fermé
   - Visible dans le catalogue mais avec `availability: CLOSED`
   - Non modifiable

### Calcul de Disponibilité

```
SI statut = CLOSED
  → availability = CLOSED

SINON SI statut ≠ PUBLISHED
  → availability = CLOSED (ne devrait pas arriver dans le catalogue)

SINON SI places réservées >= capacité
  → availability = FULL

SINON
  → availability = AVAILABLE
```

## 📊 Cas d'Usage

### 1. Page d'Accueil - Événements à Venir
```http
GET /api/events/catalog?startDate=2026-12-01T00:00:00Z&size=6&sort=startsAt,asc
```

### 2. Page de Catégorie - Concerts
```http
GET /api/events/catalog?category=Music&size=12
```

### 3. Recherche Utilisateur
```http
GET /api/events/catalog?search=rock festival
```

### 4. Événements Locaux
```http
GET /api/events/catalog?location=Paris&startDate=2026-12-01T00:00:00Z
```

### 5. Navigation par Page
```http
# Page 1
GET /api/events/catalog?page=0&size=10

# Page 2
GET /api/events/catalog?page=1&size=10

# Page 3
GET /api/events/catalog?page=2&size=10
```

## 🧪 Tests avec HTTP Client

Un fichier de tests complet est disponible : `event-service-catalog.http`

Utilisez-le avec votre client HTTP préféré (IntelliJ HTTP Client, VS Code REST Client, etc.).

## 🚀 Prochaines Étapes

1. **Intégration Booking Service**
   - Récupérer le nombre réel de places réservées
   - Calculer précisément la disponibilité (AVAILABLE vs FULL)

2. **Cache**
   - Mettre en cache les résultats du catalogue
   - Invalidation sur création/modification d'événement

3. **Elasticsearch**
   - Recherche full-text avancée
   - Suggestions de recherche
   - Recherche par proximité géographique

4. **Filtres Additionnels**
   - Par fourchette de prix
   - Par disponibilité directe
   - Par nombre de places disponibles

## 💡 Conseils d'Optimisation

1. **Toujours paginer** : Ne pas récupérer tous les résultats d'un coup
2. **Utiliser le tri** : Ordonner par date pour événements à venir
3. **Combiner les filtres** : Plus de filtres = résultats plus pertinents
4. **Cacher côté client** : Réutiliser les résultats déjà chargés
