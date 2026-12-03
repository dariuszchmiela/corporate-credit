# Development

## Setup from scratch

Prerequisites: JDK 25, Podman with `podman compose`, nvm, Google Chrome (Karma runs ChromeHeadless).

```bash
git clone https://github.com/dariuszchmiela/corporate-credit
cd corporate-credit

# database
cd backend && podman compose up -d

# backend on :8080 (Liquibase creates the schema on start)
./mvnw spring-boot:run          # add CREDIT_VAT_REGISTRY_ENABLED=false to work offline

# frontend on :4200, in another terminal
cd frontend && nvm use && npm ci && npm start
```

Log in with a [demo account](security.md#roles-and-demo-accounts). Backend tests with Podman need the socket described in [testing](testing.md#podman).

## Continuous integration

`.github/workflows/ci.yml` runs on push and pull request to `main`, two jobs in parallel; a newer run on the same ref cancels the older one.

- `backend`: Temurin JDK 25, Maven cache, `./mvnw --batch-mode verify`; on failure the surefire and failsafe reports are uploaded as an artifact.
- `frontend`: Node from `frontend/.nvmrc`, npm cache, `npm ci`, tests with `--watch=false --browsers=ChromeHeadless`, `npm run build`.

## Conventions

From [CLAUDE.md](../CLAUDE.md):

- Commits go straight to `main` after `./mvnw verify` is green; one commit per task; message `<PARENT>_<N> Message` in English (for example `FE_4 Add role guard and conditional basic challenge`); the body lists the tests; no `Co-Authored-By`.
- Java: no `var`, no magic numbers or strings, SLF4J logger in services, controllers and filters, short methods, configuration from properties, comments only when the code cannot say it.
- API: DTOs as records, Bean Validation, errors as `ProblemDetail` from `@RestControllerAdvice`.
- Tests: every change comes with tests, JUnit 6, test constants local to the test class.
- Frontend: standalone components, lazy `loadComponent` routes, typed forms, `OnPush`, no `any`, HTTP services in `core/api`; before a commit run the frontend tests and `npm run build`.
- Docs: a behavior change updates the matching file in `docs/`; a new decision is a new ADR.

## Docs bundle for NotebookLM

`docs/notebooklm/corporate-credit-full.md` joins `README.md` and the files of `docs/` (without `openapi.yaml`) into one file, in the order README, architecture, domain, data model, API, MF integration, security, frontend, testing, operations, development, ADRs, glossary, each part under a `# File: <path>` header. Rebuild it after every docs change:

```bash
scripts/build-docs-bundle.sh
```

`DocsBundleTest` fails when the committed bundle differs from the script output and prints this command.

## Checklist: adding an endpoint

1. Request and response as records in `creditapplication` (or a new package), with Bean Validation on the request.
2. Service method with the business rules; domain exceptions for rule violations.
3. Controller method with a logger line, `@Operation` and `@ApiResponse` for every status.
4. Map new exceptions in `ApiExceptionHandler` to `ProblemDetail`.
5. Add the request rule in `SecurityConfiguration`; unlisted paths need login only.
6. Schema change: a new Liquibase changeset file included in the master changelog; entity and mapper updated.
7. Tests: unit test of the service, `@WebMvcTest` for the controller, `SecurityAuthorizationTest`-style tests for the roles, a database test when persistence changes.
8. Regenerate `docs/api/openapi.yaml` ([API](api.md#regenerating-the-contract)).
9. Update [api.md](api.md) and the other affected docs; add an ADR for a new decision; rebuild the docs bundle.
10. Frontend: method in `core/api`, model, component and tests when the UI changes.
11. `./mvnw verify` in `backend`, tests and build in `frontend`, commit, push, wait for CI.
