# Frontend

Angular 15.2 application in `frontend/`, standalone components, `ChangeDetectionStrategy.OnPush`, typed reactive forms, no `any`.

## Structure

```
frontend/src/app
├── app-routing.module.ts      routes and guards
├── app.module.ts              bootstrap, provideHttpClient(withInterceptors([authInterceptor]))
├── app.component.*            header with login name and "Log out"
├── core
│   ├── api                    CreditApplicationApi, models, ProblemDetail helpers
│   ├── auth                   AuthService, interceptor, authGuard, roleGuard
│   └── ui                     FlashMessageService
└── features
    ├── applications           list, details (with decision panel), create form
    └── login
```

HTTP services live in `core/api`; the models mirror the backend records (`CreditApplicationResponse`, `CreditApplicationRequest`, `DecisionRequest`, `ProblemDetail`).

## Routes

Components are lazy loaded with `loadComponent`.

| Path | Component | Guards |
|---|---|---|
| `` | redirect to `applications` | none |
| `login` | `LoginComponent` | none |
| `applications` | `ApplicationListComponent` | `authGuard` |
| `applications/new` | `ApplicationCreateComponent` | `authGuard`, `roleGuard` with `data: { role: 'ANALYST' }` |
| `applications/:id` | `ApplicationDetailsComponent` | `authGuard` |

```mermaid
flowchart TD
    start([navigate]) --> auth{logged in?}
    auth -- no --> login["/login?returnUrl=..."]
    auth -- yes --> needs{route needs a role?}
    needs -- no --> page([page])
    needs -- yes --> has{has the role?}
    has -- yes --> page
    has -- no --> list["/applications + flash message"]
```

The list keeps its state in query parameters (`status`, `page`, `size`, `sort`). Role aware UI: "New application" is shown for ANALYST, the decision panel (only for a `SUBMITTED` application) for APPROVER.

## Authentication

- `AuthService.login` calls `GET /api/v1/me` with a Basic header and keeps the user and the header value in memory (a `BehaviorSubject`). Nothing goes to `localStorage` or `sessionStorage`; a reload logs out.
- `authInterceptor` (functional, `withInterceptors`) handles URLs starting with `/api`: it adds `X-Requested-With: XMLHttpRequest` and, when logged in, the `Authorization` header. On a 401 it logs out and navigates to `/login?returnUrl=<current url>`. A request that brings its own `Authorization` header (the login call) does not trigger that redirect, so a wrong password stays on the login form.
- `LoginComponent` shows "Invalid login or password" for 401 and ignores a `returnUrl` that is not a local path.
- `roleGuard` redirects to `/applications` and shows a message through `FlashMessageService`; the list shows it until dismissed.

## Mapping errors onto forms

`applyProblemToForm` (`core/api/problem-form-errors.ts`) is shared by the create form and the decision panel:

- violations from `ProblemDetail.errors` are attached to the control with the same name as `field` (error key `server`) and the control is marked as touched;
- violations without a matching control and every other error (422, 503, 409, network) become one message shown above the form, taken from `detail`.

Client-side validation mirrors the backend, but the backend is the source of truth. On the details page a 409 or 404 on decide shows the message and reloads the application.

## Development

- Node 18 is pinned in `frontend/.nvmrc` (`nvm use`) and CI reads the same file. Angular is 15.2 (`package.json`, `@angular/core ^15.2.0`).
- TODO: verify the reason for choosing Node 18; the repository records the pin, not the motivation ([ADR 0008](adr/0008-angular-15-on-node-18.md)).
- `npm start` serves on http://localhost:4200 with `proxy.conf.json` (`/api` and `/actuator` to `http://localhost:8080`).
- Tests: Jasmine and Karma, see [testing](testing.md).
