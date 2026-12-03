# Architecture

## Context

```mermaid
flowchart LR
    user([Analyst / Approver]) -->|browser| fe[Angular frontend]
    fe -->|"HTTP /api, Basic auth"| api[Spring Boot API]
    api -->|JDBC| db[(PostgreSQL)]
    api -->|"HTTPS GET /search/nip"| mf[VAT white list<br/>Ministry of Finance]
```

- The frontend is a separate Angular application. In development `ng serve` proxies `/api` and `/actuator` to `localhost:8080` (`frontend/proxy.conf.json`).
- The API stores applications in PostgreSQL and calls the MF VAT white list before storing a new application ([integration](integration-vat-registry.md)).
- There is no message broker, cache or other external system in the repository.

## Containers

| Container | Technology | Source |
|---|---|---|
| Frontend | Angular 15, standalone components | `frontend/` |
| API | Java 25, Spring Boot 4.2 | `backend/` |
| Database | PostgreSQL 18 (`backend/compose.yaml`) | schema in `backend/src/main/resources/db/changelog` |
| External | MF VAT white list | `vatregistry` package |

## Backend packages

Base package `pl.dchmiela.corporatecredit`.

| Package | Responsibility |
|---|---|
| `creditapplication` | domain record, service, controller, JPA entity and repository, request/response records, domain exceptions |
| `vatregistry` | HTTP Service Client for the MF API, retry and concurrency limit, verifier |
| `security` | `SecurityFilterChain`, in-memory users from properties, `GET /api/v1/me`, 401/403 handlers |
| `api` | `ApiExceptionHandler` (`ProblemDetail` for all errors), `PageResponse` |
| `config` | `Clock` bean, OpenAPI info |

```mermaid
flowchart LR
    security --> creditapplication
    creditapplication --> vatregistry
    creditapplication --> api
    api --> creditapplication
    api --> vatregistry
```

`security` depends on `creditapplication` only for the path constants of the controller. `api` and `creditapplication` depend on each other: `ApiExceptionHandler` maps the domain exceptions and the controller returns `PageResponse`. `config` and `vatregistry` import nothing from the other packages.

Inside `creditapplication` the domain record `CreditApplication` is separate from the JPA entity `CreditApplicationEntity`; `CreditApplicationMapper` converts between them and `JpaCreditApplicationRepository` hides Spring Data behind the `CreditApplicationRepository` interface ([ADR 0005](adr/0005-domain-record-separate-from-entity.md)).

## Submitting an application

`POST /api/v1/credit-applications`

```mermaid
sequenceDiagram
    actor A as Analyst
    participant C as CreditApplicationController
    participant S as CreditApplicationService
    participant V as VatRegistryVerifier
    participant G as VatRegistryGateway
    participant MF as MF VAT white list
    participant R as Repository
    participant DB as PostgreSQL

    A->>C: POST body + Basic credentials
    Note over C: Security filter checks role ANALYST,<br/>Bean Validation checks the body
    C->>S: create(request, login)
    S->>S: validate amount and term against properties
    S->>V: verify(taxId)
    V->>G: search(taxId, date in configured zone)
    loop up to 1 + max-retries attempts
        G->>MF: GET /search/nip/{nip}?date=...
        MF-->>G: 5xx or timeout (retried with growing delay)
    end
    G-->>V: response or exception
    alt statusVat is Czynny
        V-->>S: ok
        S->>R: save(application, status SUBMITTED, createdBy = login)
        R->>DB: INSERT
        S-->>C: saved application
        C-->>A: 201 Created + Location
    else missing, not active or HTTP 400 from MF
        V-->>A: 422 (VatVerificationException)
    else retries exhausted or other MF error
        V-->>A: 503 (VatRegistryUnavailableException)
    end
```

Limit violations are raised before the MF call and give 400 with an `errors` array. When `credit.vat-registry.enabled` is `false` the verifier returns without calling the MF.

## Related

[Domain](domain.md) · [Integration with MF](integration-vat-registry.md) · [Security](security.md) · [API](api.md)
