# Itadaki

POC d'application de nutrition : analyse d'une photo de plat par IA (Spring AI + Groq).

## Prérequis
Java 21, Node 22, Docker (base de données et tests), une clé API Groq.

## Lancement
```bash
# Back (port 8080)
cd backend
cp -n .env.example .env   # puis renseigner GROQ_API_KEY (clé gsk_…), DB_PASSWORD, et DB_PORT si 5432 est pris
docker compose --env-file .env -f ../compose.yaml up -d   # PostgreSQL
./mvnw spring-boot:run

# Front (port 5173), dans un autre terminal
cd frontend
npm install
npm run dev
```

- Swagger : http://localhost:8080/swagger-ui.html
- Tests : `cd backend && ./mvnw test` (back), `cd frontend && npm test` (unitaires front), `cd frontend && npm run e2e` (Selenium + Chrome, en mode simulé : ni back ni clé Groq nécessaires)
- Documentation : [contrat d'API](docs/API.md), [diagrammes UML](docs/UML.md)

## Base de données

Il n'y a **rien à créer à la main** : Hibernate crée les tables au démarrage du back (`spring.jpa.hibernate.ddl-auto=update`) et ne touche pas aux tables existantes. Une nouvelle table ajoutée par une mise à jour du code apparaît donc simplement au prochain `./mvnw spring-boot:run`.

Tables : `meal`, `analysis`, `user_goal`, `hydration_log`, `weight_entry` (schéma dans [docs/UML.md](docs/UML.md)).

Pour les consulter :
```bash
docker compose --env-file backend/.env -f compose.yaml exec db psql -U itadaki -d itadaki -c '\dt'
```

Pour repartir d'une base vide : `docker compose --env-file backend/.env -f compose.yaml down -v` (supprime les données), puis relancer le back.
