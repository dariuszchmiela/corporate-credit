# corporate-credit

[![CI](https://github.com/dariuszchmiela/corporate-credit/actions/workflows/ci.yml/badge.svg)](https://github.com/dariuszchmiela/corporate-credit/actions/workflows/ci.yml)

A company submits a credit application with its tax ID, amount, currency and term.
The backend checks the amount and term against configured limits and verifies the company in the Polish VAT white list (Ministry of Finance) before storing the application.
An analyst then approves it, or rejects it with a reason, and every application keeps its status and decision history.

## Stack

- Backend: Java 25, Spring Boot 4.2, Maven, Liquibase, PostgreSQL 18
- Frontend: Angular 15 (standalone components), Node 18
- Tests: JUnit 6, Testcontainers, Jasmine and Karma
- CI: GitHub Actions

## Architecture

```
 +-----------+      +-----------------+      +------------+
 |  Angular  | ---> |  Spring Boot    | ---> | PostgreSQL |
 |    FE     | HTTP |      API        | JDBC +------------+
 +-----------+      |                 |
                    |                 |      +-----------------------+
                    |                 | ---> | VAT white list (MF)   |
                    +-----------------+ HTTP +-----------------------+
```

## Run locally

1. Start PostgreSQL:

   ```bash
   cd backend
   podman compose up -d
   ```

2. Start the backend (Liquibase creates the schema on startup):

   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

3. Start the frontend, which proxies `/api` and `/actuator` to `localhost:8080`:

   ```bash
   cd frontend
   nvm use
   npm ci
   npm start
   ```

   Open http://localhost:4200.

Database settings come from `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` and `DB_PASSWORD`; the defaults match `backend/compose.yaml`.
Running the backend tests on Podman is described in [backend/README.md](backend/README.md).

## Security

The API uses HTTP Basic with in-memory demo users defined in `credit.security.users` (BCrypt hashes in `application.yml`).

| Login | Password | Roles | Can |
|---|---|---|---|
| `analyst` | `analyst123` | ANALYST | submit and read applications |
| `approver` | `approver123` | APPROVER | decide and read applications |
| `senior` | `senior123` | ANALYST, APPROVER | everything, but never decides an application submitted by the same login |

```bash
curl -u analyst:analyst123 http://localhost:8080/api/v1/credit-applications
```

`/actuator/health/**` and `/actuator/info` are public; the rest of Actuator and Swagger UI need a login.

The frontend shows a login page (`/login`) and sends the credentials as a Basic header on every `/api` call.
The session lives only in memory, so a page reload logs out. `GET /api/v1/me` returns the login and roles that the UI uses:
"New application" is visible for ANALYST and the decision panel for APPROVER.
A 401 from the API logs out and returns to the login page.

## API docs and operations

With the backend on `localhost:8080`:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Actuator health: http://localhost:8080/actuator/health
- Actuator metrics: http://localhost:8080/actuator/metrics

The `prod` profile turns Swagger UI and the OpenAPI JSON off.

## Technical decisions

- **HTTP Service Client instead of Feign.** The VAT white list client is a declarative interface built on Spring's own HTTP interface support, with no extra dependency.
- **`@Retryable` from Spring Framework 7.** Calls to the VAT white list retry with exponential backoff, and a concurrency limit protects the registry; both are configured in properties.
- **Liquibase with `ddl-auto: validate`.** Liquibase owns the schema and Hibernate only checks that entities match it.
- **Testcontainers.** Integration tests run against a real PostgreSQL instead of an in-memory database.
- **`ProblemDetail` for errors.** All errors come from one `@RestControllerAdvice` with field violations in an `errors` array, so the frontend maps them onto form fields.
- **Four eyes rule.** Each application stores `created_by`; deciding your own application returns 403, so the rule holds even for a user with both roles.
- **Stateless HTTP Basic with `SecurityFilterChain`.** 401 and 403 are rendered as `ProblemDetail` by the same `@RestControllerAdvice` as every other error.
- **`@Version` for optimistic locking.** Two analysts deciding the same application cannot overwrite each other; the loser gets 409.
