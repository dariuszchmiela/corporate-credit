# Testing

## Pyramid

Counts come from the surefire reports (backend) and the Jasmine specs (frontend) at the time of writing; both suites are run by CI.

| Kind | Tests | Classes | How |
|---|---|---|---|
| Backend, plain unit (no Spring) | 37 | `CreditApplicationServiceTest` (22), `CreditApplicationTest` (14), `DocsBundleTest` (1, runs `scripts/build-docs-bundle.sh`) | JUnit 6, stub repository and Mockito |
| Backend, web slice | 39 | `CreditApplicationControllerTest` (14), `CreditApplicationListTest` (6), `CreditApplicationVatVerificationTest` (3), `CurrentUserControllerTest` (4), `SecurityAuthorizationTest` (12) | `@WebMvcTest`, MockMvc, Spring Security test |
| Backend, context runner | 16 | `CreditApplicationPropertiesTest` (5), `VatRegistryVerifierTest` (11) | `ApplicationContextRunner`; the second one against WireMock |
| Backend, database | 36 | `JpaCreditApplicationRepositoryTest` (6, `@DataJpaTest`), `CorporateCreditApplicationTests` (1), `CreditApplicationListPersistenceTest` (7), `CreditApplicationPersistenceTest` (1), `CreditDecisionPersistenceTest` (4), `ActuatorAndApiDocsTest` (10), `ProdProfileApiDocsTest` (3), `CreatedByMigrationTest` (3), `OpenApiSnapshotTest` (1) | Testcontainers PostgreSQL |
| Frontend | 68 | 11 spec files next to the code | Jasmine and Karma, ChromeHeadless |

Backend total: 37 + 39 + 16 + 36 = 128 tests.

All backend tests are named `*Test` or `*Tests` and run in the surefire phase; there is no separate failsafe run, although the plugin version is managed by Spring Boot.

## Testcontainers

`PostgresContainerConfiguration` starts `docker.io/library/postgres:18` with `@ServiceConnection`; `CreatedByMigrationTest` starts the same image with `@Testcontainers` and runs Liquibase itself. On GitHub Actions the Docker of the runner is used with no extra settings.

### Podman

Tests need the Podman API socket (details also in [backend/README.md](../backend/README.md)):

```bash
systemctl --user enable --now podman.socket
export DOCKER_HOST=unix://$XDG_RUNTIME_DIR/podman/podman.sock
export TESTCONTAINERS_RYUK_DISABLED=true
```

## WireMock

`wiremock-standalone` (test scope) serves the MF fixtures from `backend/src/test/resources/vatregistry/` in `VatRegistryVerifierTest`: success, exempt, unknown, HTTP 400, retries with a scenario (500, 500, 200), timeouts, the day boundary in the configured zone, WARN logs without the NIP and the concurrency limit.

## Running

| What | Command |
|---|---|
| everything in the backend | `cd backend && ./mvnw verify` |
| one class | `cd backend && ./mvnw test -Dtest=CreditApplicationServiceTest` |
| rebuild the docs bundle | `scripts/build-docs-bundle.sh` |
| regenerate the OpenAPI snapshot | `cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true` |
| frontend tests | `cd frontend && nvm use && npm test -- --watch=false --browsers=ChromeHeadless` |
| frontend build | `cd frontend && npm run build` |

Test constants are local to each test class ([development](development.md#conventions)).
