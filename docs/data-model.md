# Data model

One table, `credit_application`, managed by Liquibase. Hibernate runs with `ddl-auto: validate` ([ADR 0003](adr/0003-liquibase-with-ddl-validate.md)).

```mermaid
erDiagram
    credit_application {
        uuid id PK
        varchar_200 company_name
        varchar_10 tax_id
        numeric_14_2 amount
        varchar_3 currency
        int term_months
        varchar_20 status
        timestamptz created_at
        varchar_100 created_by
        timestamptz decided_at "nullable"
        varchar_500 decision_reason "nullable"
        bigint version
    }
```

## Columns

| Column | Type | NOT NULL | Added in |
|---|---|---|---|
| `id` | `uuid` (primary key) | yes | 001 |
| `company_name` | `varchar(200)` | yes | 001 |
| `tax_id` | `varchar(10)` | yes | 001 |
| `amount` | `numeric(14,2)` | yes | 001 |
| `currency` | `varchar(3)` | yes | 001 |
| `term_months` | `int` | yes | 001 |
| `status` | `varchar(20)` | yes | 001 |
| `created_at` | `timestamp with time zone` | yes | 001 |
| `decided_at` | `timestamp with time zone` | no | 002 |
| `decision_reason` | `varchar(500)` | no | 002 |
| `version` | `bigint`, default 0 | yes | 002 |
| `created_by` | `varchar(100)`, no default | yes | 004 |

`currency` and `status` are stored as strings (`@Enumerated(EnumType.STRING)`). There is no unique constraint on `tax_id`.

## Indexes

| Index | Columns | Added in |
|---|---|---|
| primary key | `id` | 001 |
| `idx_credit_application_status_created_at` | `status`, `created_at` | 003 |

## Changesets

Master file: `backend/src/main/resources/db/changelog/db.changelog-master.yaml`, files in `changes/`.

| Id | File | What it does |
|---|---|---|
| 001 | `001-create-credit-application.yaml` | creates the table with the first eight columns |
| 002 | `002-add-credit-decision.yaml` | adds `decided_at`, `decision_reason` and `version` (default 0, NOT NULL) |
| 003 | `003-add-status-created-at-index.yaml` | adds the index on `status`, `created_at` |
| 004 | `004-add-created-by.yaml` | adds `created_by` NOT NULL with default `legacy` (existing rows become `legacy`), then drops the default so new rows must provide it |

`CreatedByMigrationTest` runs the changelog up to 003, inserts a row, migrates to the end and checks the `legacy` value and the NOT NULL rule.
