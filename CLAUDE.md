# Project Guidelines

## Stack
- Java 25, Spring Boot 4.2
- Maven Wrapper in `backend`
- Angular 15 in `frontend`
- Base package: `pl.dchmiela.corporatecredit`

## Build
- Always run `./mvnw verify` in `backend` before commit. It must be green.

## Code style
- Never use `var`. Use explicit types.
- No magic numbers or strings. Use named constants.
- SLF4J logger in services, controllers and filters.
- Short methods that read like a book. Extract methods so high-level code reads as named steps.
- Configuration comes from properties, never hardcoded.
- Comments only when the code cannot say it. No AI-style comments.

## API
- DTOs as records.
- Bean Validation from the start.
- Errors as `ProblemDetail` via `@RestControllerAdvice`.

## Tests
- Every change comes with tests.
- JUnit 6.
- Test constants are local to the test class.

## Git
- Commit directly to `main` after `./mvnw verify` is green. One commit per task.
- English commit messages: `<PARENT>_<N> Message`.
- No `Co-Authored-By`.

## Workflow
- Read existing code first.
- List test cases in the commit body.
- Check the docs instead of guessing APIs.

## Frontend
- Angular 15.2 on Node 18, pinned in `frontend/.nvmrc` (`nvm use`).
- Standalone components with lazy `loadComponent` routes.
- Typed forms, `ChangeDetectionStrategy.OnPush`, no `any`.
- HTTP services live in `core/api`.
- Tests with Jasmine and Karma.
- Before commit: `npm test -- --watch=false --browsers=ChromeHeadless` and `npm run build` in `frontend` must be green.

## Docs
- Documentation lives in `docs/`, start from `README.md`.
- Every behavior change updates the matching file in `docs/` in the same commit.
- A new technical decision is a new ADR in `docs/adr/` (Context, Decision, Consequences, Alternatives).
- An API change also regenerates `docs/api/openapi.yaml`: `cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true`. The test fails when the file is stale.
- After any docs change run `scripts/build-docs-bundle.sh`; `DocsBundleTest` fails when `docs/notebooklm/corporate-credit-full.md` is stale.
- Write only what the code, configuration or tests confirm. Mark the rest `TODO: verify`.
