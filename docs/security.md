# Security

Authentication and authorization are in `backend/src/main/java/pl/dchmiela/corporatecredit/security` (Spring Security 7, `SecurityFilterChain` with the lambda DSL). The setup is a demo, see [limitations](#what-is-not-there).

## Roles and demo accounts

Users come from `credit.security.users` in `application.yml` (in-memory, BCrypt hashes).

| Login | Password | Roles |
|---|---|---|
| `analyst` | `analyst123` | ANALYST |
| `approver` | `approver123` | APPROVER |
| `senior` | `senior123` | ANALYST, APPROVER |

## Permission matrix

| Request | Anonymous | ANALYST | APPROVER | Logged in, other role |
|---|---|---|---|---|
| `GET /actuator/health/**`, `GET /actuator/info` | allowed | allowed | allowed | allowed |
| other `/actuator/**`, Swagger UI, `/v3/api-docs` | 401 | allowed | allowed | allowed |
| `POST /api/v1/credit-applications` | 401 | allowed | 403 | 403 |
| `GET /api/v1/credit-applications[/{id}]` | 401 | allowed | allowed | 403 |
| `POST /api/v1/credit-applications/{id}/decision` | 401 | 403 | allowed | 403 |
| `GET /api/v1/me` and any other path | 401 | allowed | allowed | allowed |

`SecurityAuthorizationTest`, `CurrentUserControllerTest` and `ActuatorAndApiDocsTest` cover these rows. On top of the role rule, the [four eyes rule](domain.md#four-eyes-rule) blocks deciding your own application with 403.

## Basic authentication and the browser

- Authentication is HTTP Basic and stateless (`SessionCreationPolicy.STATELESS`); every request carries the `Authorization` header.
- A 401 is a `ProblemDetail` rendered by `ApiExceptionHandler` (the entry point and the access denied handler delegate to it through `DelegatingProblemHandlers`).
- A 401 carries `WWW-Authenticate: Basic realm="corporate-credit"` so that tools like `curl` and browsers can react to the challenge.
- A browser shows its own login dialog when it sees that header, even for XHR. The Angular interceptor therefore sends `X-Requested-With: XMLHttpRequest` on every `/api` call and the backend leaves the header out for such requests, so the application keeps control of the login form.

## CSRF

CSRF protection stays on for the whole application except `/api/**`, which is ignored. The API is stateless and authenticated by a header on every request, with no session cookie a forged request could use. The code comment in `SecurityConfiguration` says the same.

## Four eyes

`CreditApplicationService.decide` receives the login from the controller (`Principal`), compares it with `created_by` and throws `FourEyesViolationException`, which `ApiExceptionHandler` maps to 403 with a clear `detail`.

## What is not there

These are deliberate limits of the demo, not oversights fixed elsewhere:

- No OAuth2 / OpenID Connect and no external identity provider; users are three entries in `application.yml`, committed with their hashes.
- No user management, password change, password policy, lockout or rate limiting.
- No TLS configuration in this repository; Basic credentials are only as safe as the transport in front of the app.
- The decision maker is not stored (no `decided_by`), so there is no audit trail of who decided.
- The frontend keeps the Basic credentials in memory, so a page reload logs the user out ([frontend](frontend.md#authentication)).
- No CORS configuration; the frontend reaches the API through the dev proxy.
