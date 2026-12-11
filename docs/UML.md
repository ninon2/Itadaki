# Diagrammes UML d'Itadaki

Les diagrammes sont écrits en [Mermaid](https://mermaid.js.org/) : GitHub et VS Code (extension Markdown Preview Mermaid Support) les affichent directement.

## 1. Modèle de données (classes d'entité)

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

`UserGoal` (objectif unique), `HydrationLog` et `WeightEntry` (une ligne par jour) sont indépendantes des repas.

## 2. Architecture du back (couches)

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

Les calories et le score d'équilibre sont calculés côté serveur (`NutritionCalculator`, `MealBalance`), jamais par l'IA.

## 3. Séquence : analyse d'une photo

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

## 4. Séquence : question au coach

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

## 5. Cas d'utilisation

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
