# Diagrammes UML d'Itadaki

Chaque diagramme est fourni en image (dossier [docs/uml/](uml/), PNG prêt à insérer dans un rapport) avec sa source [Mermaid](https://mermaid.js.org/) (fichiers `.mmd`), modifiable et affichée directement par GitHub.

## 0. Diagramme de classes du back (généré depuis le code)

![diagramme de classes du back](uml/diagramme-classes-back.png)

Toutes les classes du back, rangées par package (controller, service, repository, entity, ai, mapper, storage), avec les héritages et les dépendances entre couches. Les DTO (21 records), les exceptions, la configuration et la classe de démarrage sont masqués pour rester lisible. Le diagramme est généré automatiquement depuis les sources, il ne peut donc pas être en retard sur le code : `python3 scripts/gen_uml.py core docs/uml/diagramme-classes-back.mmd`, puis rendu avec mermaid-cli (voir l'en-tête du script).

## 1. Modèle de données (classes d'entité)

![modele de donnees](uml/modele-de-donnees.png)

<details><summary>Source Mermaid</summary>

```mermaid
classDiagram
    direction LR
    class Meal {
        Long id
        String photoKey
        String photoContentType
        Instant eatenAt
        Instant createdAt
    }
    class Analysis {
        Long id
        int attempt
        AnalysisSource source
        String feedback
        String dishName
        double carbsG
        double fatG
        double proteinG
        int calories
        Double confidence
        String comment
        Instant createdAt
    }
    class Ingredient {
        String name
        Double quantityG
        Double carbsG
        Double fatG
        Double proteinG
    }
    class AnalysisSource {
        <<enumeration>>
    }
    class UserGoal {
        Long id
        int dailyCalories
    }
    class HydrationLog {
        LocalDate day
        int glasses
    }
    class WeightEntry {
        LocalDate day
        double weightKg
    }
    Meal "1" *-- "1..*" Analysis : analyses
    Analysis "1" *-- "0..*" Ingredient : ingredients (JSON)
    Analysis --> AnalysisSource
```

</details>

`UserGoal` (objectif unique), `HydrationLog` et `WeightEntry` (une ligne par jour) sont indépendantes des repas.

## 2. Architecture du back (couches)

![architecture back](uml/architecture-back.png)

<details><summary>Source Mermaid</summary>

```mermaid
classDiagram
    direction TB
    class MealController
    class StatsController
    class GoalController
    class CoachController
    class HydrationController
    class WeightController
    class ChallengeController
    class MealService
    class StatsService
    class GoalService
    class HydrationService
    class WeightService
    class ChallengeService
    class CoachTools {
        <<Spring AI tools>>
    }
    class NutritionCalculator
    class MealBalance
    class DishAnalyzer {
        <<interface>>
    }
    class CoachAssistant {
        <<interface>>
    }
    class SpringAiDishAnalyzer
    class SpringAiCoachAssistant
    class AnalysisSanityCheck
    class PhotoStorage
    class MealMapper
    class ImageCompressor
    MealController --> MealService
    StatsController --> StatsService
    GoalController --> GoalService
    CoachController --> CoachAssistant
    HydrationController --> HydrationService
    WeightController --> WeightService
    ChallengeController --> ChallengeService
    MealService --> DishAnalyzer
    MealService --> NutritionCalculator
    MealService --> PhotoStorage
    MealService --> MealMapper
    MealMapper --> MealBalance
    SpringAiDishAnalyzer --> AnalysisSanityCheck
    SpringAiDishAnalyzer ..|> DishAnalyzer
    SpringAiDishAnalyzer --> ImageCompressor
    SpringAiCoachAssistant ..|> CoachAssistant
    SpringAiCoachAssistant --> CoachTools
    CoachTools --> StatsService
    CoachTools --> GoalService
    CoachTools --> HydrationService
    CoachTools --> WeightService
    CoachTools --> ChallengeService
    ChallengeService --> StatsService
    ChallengeService --> GoalService
    ChallengeService --> HydrationService
    ChallengeService --> WeightService
```

</details>

Les calories et le score d'équilibre sont calculés côté serveur (`NutritionCalculator`, `MealBalance`), jamais par l'IA.

## 3. Séquence : analyse d'une photo

![sequence analyse](uml/sequence-analyse.png)

<details><summary>Source Mermaid</summary>

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant F as Front React
    participant C as MealController
    participant S as MealService
    participant A as SpringAiDishAnalyzer
    participant G as Groq (modèle vision)
    participant D as PostgreSQL
    U->>F: choisit une photo
    F->>C: POST /api/meals (multipart)
    C->>S: analyze(photo)
    S->>A: analyze(photo)
    A->>A: réduit la photo si > 2,5 Mo
    A->>G: prompt + image
    G-->>A: JSON (plat, ingrédients, macros)
    A->>A: contrôle de cohérence (AnalysisSanityCheck)
    A-->>S: AiDishAnalysis
    S->>S: calcul des calories (NutritionCalculator)
    S->>D: enregistre Meal + Analysis
    S-->>C: Meal
    C-->>F: 201 Meal
    F-->>U: résultat modifiable
```

</details>

## 4. Séquence : question au coach

![sequence coach](uml/sequence-coach.png)

<details><summary>Source Mermaid</summary>

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant F as Front React
    participant C as CoachController
    participant A as SpringAiCoachAssistant
    participant T as CoachTools
    participant G as Groq
    U->>F: pose une question
    F->>C: POST /api/coach (question + historique)
    C->>A: answer(question, history)
    A->>T: contextSummary() : repas, objectif, eau, poids, défis
    A->>G: prompt système + données + question
    opt le modèle a besoin d'un détail
        G->>T: appel d'un tool (ex. getWeekSummary)
        T-->>G: données réelles
    end
    G-->>A: réponse
    A-->>C: texte
    C-->>F: 200 { answer }
    F-->>U: bulle du coach
```

</details>

## 5. Cas d'utilisation

![cas utilisation](uml/cas-utilisation.png)

<details><summary>Source Mermaid</summary>

```mermaid
flowchart LR
    U([Utilisateur])
    U --- a(Analyser une photo)
    U --- b(Corriger ou relancer l'analyse)
    U --- c(Consulter l'historique)
    U --- d(Voir l'évolution et l'objectif)
    U --- e(Suivre eau et poids)
    U --- f(Voir les défis de la semaine)
    U --- g(Interroger le coach)
    a -. utilise .-> IA([Groq])
    b -. utilise .-> IA
    g -. utilise .-> IA
```

</details>

## 6. Diagrammes de classes détaillés (attributs et relations)

Équivalent d'un export de diagramme IntelliJ : chaque classe montre ses attributs, et les flèches indiquent les associations (nom du champ, multiplicité) et les implémentations d'interfaces. Les 73 classes du back sont réparties en trois schémas lisibles. Ils sont générés depuis les sources Java par `scripts/gen_uml_detaille.py`, donc à jour avec le code.

### 6.1 Repas, analyse IA et stockage

![classes repas](uml/classes-detail-repas.png)

### 6.2 Objectif, statistiques, hydratation, poids et défis

![classes bien-être](uml/classes-detail-bienetre.png)

### 6.3 Coach

![classes coach](uml/classes-detail-coach.png)

Régénérer : `python3 scripts/gen_uml_detaille.py repas docs/uml/classes-detail-repas.mmd` (idem avec `bienetre` et `coach`), puis `npx @mermaid-js/mermaid-cli -i <fichier>.mmd -o <fichier>.png -c docs/uml/style-sombre.json -C docs/uml/style-sombre.css -s 3 -b "#2b2d30"`.

### 6.4 Versions simplifiées (utilisées dans la présentation)

Les mêmes idées avec moins de classes et un fond blanc, pour rester lisibles sur une diapositive.

![couches du back](uml/couches-lisible.png)

![domaine repas](uml/domaine-repas-lisible.png)
