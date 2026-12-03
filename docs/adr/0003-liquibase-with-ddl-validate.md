# 0003. Liquibase with `ddl-auto: validate`

- Status: accepted (CREDIT_3, 2026-12-03)

## Context

The schema must be versioned and reproducible, and the entities must match it.

## Decision

Liquibase owns the schema (`db/changelog/db.changelog-master.yaml`, one YAML file per changeset, [data model](../data-model.md)). Hibernate runs with `spring.jpa.hibernate.ddl-auto: validate` and `open-in-view: false`.

## Consequences

- A mismatch between an entity and the schema stops the application at startup.
- Every schema change is a new changeset, for example 004 `created_by` with a default for existing rows that is dropped afterwards; `CreatedByMigrationTest` tests it on old data.
- Integration tests start a real PostgreSQL with Testcontainers, so the changelog runs in every test run.

## Alternatives

- `ddl-auto: update` or `create`: not used.
- Flyway: not used; it is not in `pom.xml`.

TODO: verify the original motivation; the repository records the choice, not the reasons for it.
