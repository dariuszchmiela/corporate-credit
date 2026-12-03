# Domain

A **credit application** (wniosek kredytowy) is submitted by an analyst for a company and later approved or rejected by an approver.

## Fields

| Field | Type | Rule (source) |
|---|---|---|
| `id` | UUID | generated on create |
| `companyName` | string | not blank, max 200 (`CreditApplicationRequest`) |
| `taxId` | string | exactly 10 digits, regex `\d{10}` (`CreditApplicationRequest`) |
| `amount` | decimal | required, max 12 integer and 2 fraction digits (`@Digits`); between `credit.application.min-amount` and `max-amount`, bounds inclusive |
| `currency` | enum | `PLN` or `EUR` |
| `termMonths` | integer | required; between `credit.application.min-term-months` and `max-term-months`, bounds inclusive |
| `status` | enum | `SUBMITTED`, `APPROVED`, `REJECTED` |
| `createdAt` | instant | set from the UTC `Clock`, truncated to microseconds |
| `createdBy` | string | login of the submitter, max 100 in the database |
| `decidedAt` | instant, nullable | set on decision |
| `decisionReason` | string, nullable | max 500 |
| `version` | long | optimistic locking, not exposed in the API |

Limits from `application.yml`: amount 10000 to 5000000, term 1 to 120 months. Format rules (blank name, tax id pattern, scale of the amount) give 400 from Bean Validation; limit rules give 400 from the service with the same `errors` format ([API](api.md#problemdetail)).

## Decision

`DecisionRequest` has `decision` (`APPROVE` or `REJECT`, required) and `reason` (max 500). A `REJECT` without a non-blank reason is invalid (400, field `reason`). `APPROVE` maps to `APPROVED`, `REJECT` to `REJECTED`.

## Status transitions

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED: create
    SUBMITTED --> APPROVED: APPROVE
    SUBMITTED --> REJECTED: REJECT
    APPROVED --> [*]
    REJECTED --> [*]
```

Only `SUBMITTED` can change (`ApplicationStatus.canTransitionTo`). Deciding an already decided application gives 409.

## Four eyes rule

The person who submitted an application cannot decide it. `CreditApplicationService.decide` compares `createdBy` with the login of the decision maker and throws `FourEyesViolationException` (403) before the status check. The check is on the login, so a user holding both roles (`senior` in the demo) is still blocked on their own applications. The decision maker is not stored: the table has `decided_at` and `decision_reason` but no `decided_by`.

## Concurrency (`@Version`)

`CreditApplicationEntity.version` is annotated `@Version`. The domain record carries the version it was read with, so saving a decision on a stale copy throws `OptimisticLockingFailureException`, which becomes 409 "Credit application was modified concurrently, retry" (`JpaCreditApplicationRepositoryTest` covers the stale save).

## Related

[Data model](data-model.md) · [Security](security.md) · [Glossary](glossary.md)
