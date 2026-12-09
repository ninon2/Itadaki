# Contrat d'API Itadaki (v1, figé le mardi 8 décembre)

Ce fichier fait foi entre le back et le front. Toute modification se discute à trois et se fait ici d'abord, dans une PR que les deux côtés relisent.

- Base : `/api` (en dev, Vite relaie `/api` vers `http://localhost:8080`)
- Format : JSON, champs en camelCase, dates ISO 8601 en UTC (`2026-12-08T12:30:00Z`), jours en `YYYY-MM-DD`
- Masses en grammes (décimales autorisées), énergie en kcal (entier)
- Pas d'authentification (POC mono-utilisateur)
- Documentation vivante : http://localhost:8080/swagger-ui.html

## Règle de calcul (côté back, le front ne recalcule pas)

```
calories = round(4 × carbsG + 4 × proteinG + 9 × fatG)
```

## Objets

### Analysis : une estimation (IA ou correction manuelle)

```json
{
  "id": 31,
  "attempt": 1,
  "source": "AI",
  "feedback": null,
  "dishName": "Poulet basquaise et riz",
  "ingredients": [
    { "name": "poulet", "quantityG": 150 },
    { "name": "riz blanc", "quantityG": 180 },
    { "name": "poivron", "quantityG": 60 },
    { "name": "tomate", "quantityG": 80 }
  ],
  "carbsG": 58.0,
  "fatG": 14.5,
  "proteinG": 41.0,
  "calories": 527,
  "confidence": 0.78,
  "comment": "Portion d'environ 470 g estimée à partir de la taille de l'assiette.",
  "createdAt": "2026-12-08T12:31:04Z"
}
```

| Champ | Type | Notes |
|---|---|---|
| `attempt` | int | 1, 2, 3… dans l'ordre de création |
| `source` | `"AI"` \| `"AI_WITH_FEEDBACK"` \| `"USER"` | `USER` = valeurs saisies à la main |
| `feedback` | string \| null | indication donnée par l'utilisateur pour cette nouvelle analyse |
| `ingredients` | tableau | `quantityG` peut être null |
| `confidence` | number 0..1 \| null | null pour `USER` |
| `comment` | string \| null | explication courte de l'IA |

### Meal : un repas photographié, avec toutes ses analyses

```json
{
  "id": 12,
  "photoUrl": "/api/meals/12/photo",
  "eatenAt": "2026-12-08T12:30:00Z",
  "createdAt": "2026-12-08T12:31:00Z",
  "current": { "...": "la dernière Analysis, celle qui compte" },
  "analyses": [ { "...": "Analysis attempt 1" }, { "...": "Analysis attempt 2" } ]
}
```

`analyses` est trié du plus ancien au plus récent ; `current` est toujours le dernier élément.

### MealSummary : une ligne d'historique

```json
{
  "id": 12,
  "photoUrl": "/api/meals/12/photo",
  "eatenAt": "2026-12-08T12:30:00Z",
  "dishName": "Poulet basquaise et riz",
  "calories": 527,
  "carbsG": 58.0,
  "fatG": 14.5,
  "proteinG": 41.0,
  "attempts": 2
}
```

### Page<T>

```json
{
  "content": [ "...T" ],
  "page": { "number": 0, "size": 20, "totalElements": 42, "totalPages": 3 }
}
```

### Erreur (Problem Details, RFC 9457)

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Repas 99 introuvable",
  "instance": "/api/meals/99"
}
```

Le front affiche `detail`.

## Endpoints

### 1. Envoyer une photo et lancer l'analyse

`POST /api/meals` en `multipart/form-data`

| Partie | Obligatoire | Notes |
|---|---|---|
| `photo` | oui | JPEG, PNG ou WebP, 10 Mo maximum |
| `eatenAt` | non | ISO 8601 ; par défaut l'heure de l'envoi |
| `hint` | non | indication donnée dès le départ, ex. « plat végétarien » |

Réponse `201 Created` : `Meal` (avec une seule analyse). L'appel est synchrone et peut durer 5 à 20 s : le front affiche un état de chargement.

### 2. Dire à l'IA qu'elle s'est trompée (deuxième analyse)

`POST /api/meals/{id}/reanalyze`

```json
{ "feedback": "Ce n'est pas du porc mais du poulet, et il y a de la crème." }
```

`feedback` : obligatoire, 3 à 500 caractères. Réponse `200` : `Meal` avec une analyse de plus (`source = "AI_WITH_FEEDBACK"`), devenue `current`.

### 3. Corriger à la main

`PUT /api/meals/{id}/correction`

```json
{
  "dishName": "Blanquette de poulet",
  "ingredients": [ { "name": "poulet", "quantityG": 150 } ],
  "carbsG": 40,
  "fatG": 22,
  "proteinG": 38
}
```

Tous les champs sont obligatoires sauf `ingredients` (tableau vide accepté), et les nombres sont ≥ 0. Réponse `200` : `Meal` avec une analyse de plus (`source = "USER"`), calories recalculées par le back.

### 4. Historique

`GET /api/meals?from=2026-12-01&to=2026-12-08&page=0&size=20`

`from` et `to` (jours inclus) sont optionnels. Tri : `eatenAt` décroissant. Réponse `200` : `Page<MealSummary>`.

### 5. Détail d'un repas

`GET /api/meals/{id}` → `200` : `Meal`

### 6. Photo

`GET /api/meals/{id}/photo` → `200` : les octets de l'image, avec le bon `Content-Type`. S'utilise directement dans `<img src={meal.photoUrl}>`.

### 7. Supprimer un repas

`DELETE /api/meals/{id}` → `204` (photo comprise)

### 8. Statistiques par jour (graphique d'évolution)

`GET /api/stats/daily?from=2026-12-01&to=2026-12-08`

`from` et `to` sont obligatoires, 92 jours maximum. Réponse `200` : un élément par jour de l'intervalle, y compris les jours sans repas (valeurs à 0).

```json
[
  { "date": "2026-12-07", "mealCount": 0, "calories": 0, "carbsG": 0, "fatG": 0, "proteinG": 0 },
  { "date": "2026-12-08", "mealCount": 2, "calories": 1180, "carbsG": 130.5, "fatG": 41.0, "proteinG": 72.0 }
]
```

Seule l'analyse `current` de chaque repas est comptée. Les jours sont calculés en heure de Paris (`Europe/Paris`).

## Codes d'erreur

| Code | Quand |
|---|---|
| 400 | paramètre ou corps invalide, fichier qui n'est pas une image |
| 404 | repas inconnu |
| 413 | photo de plus de 10 Mo |
| 422 | l'IA estime que la photo ne montre pas de nourriture (`detail` l'explique) |
| 502 | l'IA ne répond pas ou répond un contenu inexploitable : le front propose de réessayer |

## Extension v1.1 : objectif calorique et coach nutritionnel

*Proposition à valider par le back avant fusion. Mêmes conventions que ci-dessus (JSON, erreurs Problem Details).*

### 9. Lire l'objectif calorique

`GET /api/goal` → `200`

```json
{ "dailyCalories": 1900 }
```

`dailyCalories` vaut `null` tant que l'utilisateur n'a rien défini.

### 10. Définir l'objectif calorique

`PUT /api/goal`

```json
{ "dailyCalories": 1900 }
```

Entier obligatoire, de 800 à 6000. Réponse `200` : le même objet. `400` si la valeur est absente ou hors limites.

### 11. Poser une question au coach

`POST /api/coach`

```json
{ "question": "Combien de calories me reste-t-il aujourd'hui ?" }
```

`question` : obligatoire, 3 à 500 caractères. Réponse `200` :

```json
{ "answer": "Vous avez consommé 1146 kcal sur 1900 : il vous reste 754 kcal." }
```

L'appel est synchrone et peut durer 5 à 20 s. Il est sans mémoire : chaque question est indépendante. Côté back, l'IA s'appuie sur des outils (Spring AI `@Tool`) qui lisent les données réelles : totaux d'un jour, résumé de la semaine, objectif. Elle ne reçoit pas de photo. Erreurs : `400` (question invalide), `502` (l'IA ne répond pas).
