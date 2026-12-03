# corporate-credit

[![CI](https://github.com/dariuszchmiela/corporate-credit/actions/workflows/ci.yml/badge.svg)](https://github.com/dariuszchmiela/corporate-credit/actions/workflows/ci.yml)

A company submits a credit application with its tax ID, amount, currency and term.
The backend checks the amount and term against configured limits and verifies the company in the Polish VAT white list (Ministry of Finance) before storing the application.
An analyst submits applications, an approver approves or rejects them with a reason, and nobody decides an application they submitted themselves.

Java 25, Spring Boot 4.2, PostgreSQL 18 · Angular 15 on Node 18.

## Quick start

```bash
# 1. database
cd backend && podman compose up -d

# 2. backend on :8080 (add CREDIT_VAT_REGISTRY_ENABLED=false to work without the MF)
./mvnw spring-boot:run

# 3. frontend on :4200, in another terminal
cd frontend && nvm use && npm ci && npm start
```

Log in with a demo account (`analyst` / `analyst123`, `approver` / `approver123`, `senior` / `senior123`, see [security](docs/security.md)).
Swagger UI: http://localhost:8080/swagger-ui.html (login required) · health: http://localhost:8080/actuator/health

## Documentation

| Document | Content |
|---|---|
| [Architecture](docs/architecture.md) | context, containers, packages, submit flow |
| [Domain](docs/domain.md) | fields, rules, statuses, four eyes, optimistic locking |
| [Data model](docs/data-model.md) | table, indexes, Liquibase changesets |
| [API](docs/api.md) | endpoints, errors, pagination, curl examples |
| [OpenAPI contract](docs/api/openapi.yaml) | exported from `/v3/api-docs.yaml`, checked by a test |
| [MF integration](docs/integration-vat-registry.md) | VAT white list call, retry, concurrency limit |
| [Security](docs/security.md) | roles, permission matrix, Basic auth, limitations |
| [Frontend](docs/frontend.md) | structure, routes, guards, auth, error mapping |
| [Testing](docs/testing.md) | test pyramid, Testcontainers, WireMock, commands |
| [Operations](docs/operations.md) | profiles, properties, Actuator, logs, runbook |
| [Development](docs/development.md) | setup, CI, conventions, endpoint checklist |
| [Glossary](docs/glossary.md) | Polish / English terms |
| [Decisions (ADR)](docs/adr/) | [0001](docs/adr/0001-http-service-client-instead-of-feign.md) · [0002](docs/adr/0002-retryable-from-spring-framework-7.md) · [0003](docs/adr/0003-liquibase-with-ddl-validate.md) · [0004](docs/adr/0004-own-page-response.md) · [0005](docs/adr/0005-domain-record-separate-from-entity.md) · [0006](docs/adr/0006-basic-auth-for-the-demo.md) · [0007](docs/adr/0007-no-pull-requests-commits-on-main.md) · [0008](docs/adr/0008-angular-15-on-node-18.md) |
