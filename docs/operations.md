# Operations

## Profiles

| Profile | Effect |
|---|---|
| default | Swagger UI and `/v3/api-docs` enabled (behind login) |
| `prod` | `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false` (`application-prod.yml`); both return 404 for a logged in user. Actuator health stays available |

No other profile file exists. Activate with `SPRING_PROFILES_ACTIVE=prod` (standard Spring Boot).

## Environment variables

| Variable | Default | Used for |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `corporate_credit` | database name |
| `DB_USER` | `corporate_credit` | database user |
| `DB_PASSWORD` | `corporate_credit` | database password |

`backend/compose.yaml` reads the same variables with the same defaults. Every `credit.*` property can also be set with Spring Boot relaxed binding, for example `CREDIT_VAT_REGISTRY_ENABLED=false`.

## Properties `credit.*`

Defaults from `backend/src/main/resources/application.yml`.

| Property | Default | Description |
|---|---|---|
| `credit.api-docs.title` / `description` / `version` | `Corporate Credit API` / text / `1.0.0` | OpenAPI info |
| `credit.application.min-amount` | `10000` | smallest allowed amount, inclusive |
| `credit.application.max-amount` | `5000000` | largest allowed amount, inclusive |
| `credit.application.min-term-months` | `1` | shortest term |
| `credit.application.max-term-months` | `120` | longest term |
| `credit.application.page.default-size` | `20` | list page size when `size` is missing |
| `credit.application.page.max-size` | `100` | largest allowed `size` |
| `credit.vat-registry.enabled` | `true` | `false` skips the MF verification |
| `credit.vat-registry.base-url` | `https://wykazpodatnikowvat.mf.gov.pl/api` | MF API |
| `credit.vat-registry.zone` | `Europe/Warsaw` | zone of the `date` sent to the MF |
| `credit.vat-registry.connect-timeout` | `2s` | connect timeout |
| `credit.vat-registry.read-timeout` | `5s` | read timeout |
| `credit.vat-registry.retry.max-retries` | `2` | retries after the first attempt |
| `credit.vat-registry.retry.delay` | `200ms` | delay before the first retry |
| `credit.vat-registry.retry.multiplier` | `2` | delay multiplier |
| `credit.vat-registry.concurrency-limit` | `5` | parallel MF calls |
| `credit.security.users[]` | three demo users | `username`, BCrypt `password`, `roles` ([security](security.md)) |

The application fails to start when the required `credit.application.*` values are missing or the terms are not positive (`CreditApplicationPropertiesTest`).

## Actuator and metrics

Exposed endpoints: `health`, `info`, `metrics`, `prometheus` (`management.endpoints.web.exposure.include`).

| URL | Access |
|---|---|
| `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` | public; details (such as the `db` component) are shown to a logged in user (`show-details: when-authorized`) |
| `/actuator/info` | public; contains the build version |
| `/actuator/metrics`, `/actuator/prometheus` | login required |

`/actuator/prometheus` includes `http_server_requests` (`ActuatorAndApiDocsTest`). The repository defines no custom metrics and no health indicator for the MF.

## Logs

SLF4J loggers in controllers, services and the security handlers; the log level is the Spring Boot default (no `logging.*` settings). Logs carry application ids but never the tax id: the MF client logs only attempt numbers, HTTP statuses and exception class names (`VatRegistryVerifierTest` asserts that a WARN line has no NIP).

## Runbook

### The MF does not answer

Symptom: `POST /api/v1/credit-applications` returns 503 "VAT registry is not available"; nothing is stored.

1. Look for `VAT registry call failed on attempt N: ...` (WARN), then `given up after N attempt(s)` and `VAT registry answered with status ...` or `call failed: <exception>` (ERROR).
2. Three attempts are made by default; the read timeout is 5s each, so a request can take noticeably longer before the 503.
3. Check the MF site and the network from the host. Retrying the request later is safe, nothing was saved.
4. As a last resort `CREDIT_VAT_REGISTRY_ENABLED=false` lets applications through without verification. This skips a control; use it knowingly and switch it back.

### The database does not start

1. `cd backend && podman compose ps` and `podman compose logs postgres`.
2. The application needs the `DB_*` values to match the container (defaults match `compose.yaml`). `/actuator/health` shows the `db` component when called with a login.
3. A start failure with a Liquibase or Hibernate message means the schema and the entities disagree: Liquibase owns the schema and Hibernate validates it (`ddl-auto: validate`), see [data model](data-model.md).
4. For tests, Testcontainers needs the container socket ([testing](testing.md#podman)).

### 409 on a decision

Two causes, told apart by `detail`:

- "Cannot change credit application status from X to Y": the application was already decided.
- "Credit application was modified concurrently, retry": another request changed it between read and save (`@Version`).

Reload the application (the UI does it automatically after a 409), check the status and decide again only if it is still `SUBMITTED`.
