# 0006. HTTP Basic authentication for the demo

- Status: accepted (SEC_1, 2026-12-03), revisit before real use

## Context

The API needs roles (ANALYST, APPROVER) and a four eyes rule that needs the login of the submitter ([security](../security.md)).

## Decision

HTTP Basic, stateless, with in-memory users read from `credit.security.users` (BCrypt hashes in `application.yml`). CSRF is ignored only for `/api/**`. 401 and 403 are rendered as `ProblemDetail` by `ApiExceptionHandler`. The frontend keeps the credentials in memory and sends `X-Requested-With: XMLHttpRequest`, so the backend omits `WWW-Authenticate` for it.

## Consequences

- Simple to run and to test: `user(...)`, `httpBasic(...)` and `@WebMvcTest` slices cover the rules.
- Credentials travel with every request and need TLS in front of the app; none is configured here.
- No user store, password change, lockout, SSO or audit of who decided.
- Demo hashes are committed.

## Alternatives

- OAuth2 / OpenID Connect resource server: not used; no such dependency in `pom.xml`.
- Form login with sessions: not used.

TODO: verify the original motivation beyond "demo"; the repository does not record it.
