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
