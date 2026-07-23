# Gaming Platform API

Spring Boot 3 (Java 17) REST API. Contract: [`openapi.yaml`](./openapi.yaml).
Design decisions: [`DECISIONS-API.md`](./DECISIONS-API.md).

## Run the application

A PostgreSQL instance must be reachable (see env vars below). Quick start with Docker:

```bash
docker run --name gp-pg -e POSTGRES_DB=gaming_platform -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=password -p 5432:5432 -d postgres:16

./mvnw spring-boot:run        # Linux/macOS
.\mvnw.cmd spring-boot:run    # Windows PowerShell
```

The API runs on port **8080** under the base path **`/v1`** (e.g. `http://localhost:8080/v1/auth/register`).

## Run the tests

```bash
./mvnw test        # uses an in-memory H2 database, no PostgreSQL needed
```

## Environment variables

| Variable                     | Description                          | Default                                  |
|------------------------------|--------------------------------------|------------------------------------------|
| `SPRING_DATASOURCE_URL`      | JDBC URL                             | `jdbc:postgresql://localhost:5432/gaming_platform` |
| `SPRING_DATASOURCE_USERNAME` | DB user                              | `postgres`                               |
| `SPRING_DATASOURCE_PASSWORD` | DB password                          | `parola`                                 |
| `JWT_SECRET`                 | HMAC secret for signing JWTs         | dev placeholder (override in production) |

## Quick smoke test

```bash
# register (returns a JWT)
curl -X POST http://localhost:8080/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"player_one","password":"S3cur3P@ss"}'

# call a protected endpoint
curl http://localhost:8080/v1/players/me -H "Authorization: Bearer <token>"
```
