# 0008. Angular 15 on Node 18

- Status: accepted (INIT_1, 2026-12-02)

## Context

The frontend uses Angular 15.2 (`@angular/core ^15.2.0`, `@angular/cli ~15.2.11`, TypeScript `~4.9.4`).

## Decision

Angular 15.2 on Node 18, pinned in `frontend/.nvmrc` (`nvm use`). CI installs Node from the same file (`node-version-file`). Components are standalone with lazy `loadComponent` routes inside an `AppModule` root; HTTP uses `provideHttpClient(withInterceptors(...))`, and guards and the interceptor are functions.

## Consequences

- Developers and CI run the same Node major.
- Only Angular 15 APIs are available; code written for later Angular versions will not compile.
- Tests run on Karma and Jasmine with ChromeHeadless.
- Upgrading Angular and Node is a separate change, and this file should then be superseded by a new ADR.

## Alternatives

- A newer Angular and Node: not used.

TODO: verify why Angular 15 and Node 18 were chosen; the repository records the pin, not the reason.
