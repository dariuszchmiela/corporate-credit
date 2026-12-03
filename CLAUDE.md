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
