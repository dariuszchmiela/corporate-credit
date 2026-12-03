# 0005. Domain record separate from the JPA entity

- Status: accepted (CREDIT_3, 2026-12-03)

## Context

The application needs a model with business behavior and a model mapped to the table.

## Decision

`CreditApplication` is an immutable record with the business rule `decide(...)`. `CreditApplicationEntity` is the JPA class annotated for the table. `CreditApplicationMapper` converts both ways; `JpaCreditApplicationRepository` implements the `CreditApplicationRepository` interface used by the service.

## Consequences

- The service and its tests (`CreditApplicationServiceTest`) work with a stub repository and no Spring context.
- The record carries `version`, so an old copy saved after another decision triggers the optimistic lock (409).
- Every new field is added in four places: record, entity, mapper and a changeset (as with `created_by`).
- `createdAt` is truncated to microseconds so the response matches what PostgreSQL stores.

## Alternatives

- Using the entity as the domain model: not used.

TODO: verify the original motivation; the repository records the choice, not the reasons for it.
