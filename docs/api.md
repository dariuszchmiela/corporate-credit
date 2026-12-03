# API

Base path `/api/v1`. JSON in and out. All endpoints need HTTP Basic credentials ([security](security.md)). The machine readable contract is [api/openapi.yaml](api/openapi.yaml), checked against the running code by `OpenApiSnapshotTest`.

With the backend running, Swagger UI is at http://localhost:8080/swagger-ui.html (login required; disabled by the `prod` profile).

## Endpoints

| Method | Path | Role | Success | Errors |
|---|---|---|---|---|
| POST | `/credit-applications` | ANALYST | 201 + `Location` | 400, 401, 403, 422, 503 |
| GET | `/credit-applications` | ANALYST, APPROVER | 200 page | 400, 401, 403 |
| GET | `/credit-applications/{id}` | ANALYST, APPROVER | 200 | 401, 403, 404 |
| POST | `/credit-applications/{id}/decision` | APPROVER | 200 | 400, 401, 403, 404, 409 |
| GET | `/me` | any logged in user | 200 | 401 |

- Create body: `companyName`, `taxId`, `amount`, `currency` (`PLN`/`EUR`), `termMonths` ([rules](domain.md)).
- Decision body: `decision` (`APPROVE`/`REJECT`) and `reason` (required for `REJECT`, max 500).
- Response of an application: `id`, `companyName`, `taxId`, `amount`, `currency`, `termMonths`, `status`, `createdAt`, `decidedAt`, `decisionReason`.
- `/me` returns `username` and `roles` without the `ROLE_` prefix.
- A malformed `id` or an unknown `status` value gives 400 without an `errors` array.

## List: pagination, filter, sorting

| Parameter | Default | Rule |
|---|---|---|
| `status` | all | `SUBMITTED`, `APPROVED` or `REJECTED` |
| `page` | `0` | zero or greater |
| `size` | `20` | 1 to `credit.application.page.max-size` (100) |
| `sort` | `createdAt,desc` | `createdAt` or `amount`, optionally `,asc` or `,desc` (case-insensitive direction; ascending without a direction) |

`id` is added as a tie-breaker. The response is `PageResponse`: `content`, `page`, `size`, `totalElements`, `totalPages`.

## ProblemDetail

All errors are `ProblemDetail` (`application/problem+json`) from `ApiExceptionHandler`. The body has `title`, `status` and `detail`; validation errors add `errors`, a list of `{field, message}`. Examples below are real responses from a local run.

**400 validation**

```json
{"detail":"Request validation failed","status":400,"title":"Bad Request","errors":[{"field":"taxId","message":"must be exactly 10 digits"},{"field":"companyName","message":"must not be blank"}]}
```

**400 limits** (same shape, produced by the service)

```json
{"detail":"Request validation failed","status":400,"title":"Bad Request","errors":[{"field":"amount","message":"must be between 10000 and 5000000"},{"field":"termMonths","message":"must be between 1 and 120"}]}
```

**403 four eyes**

```json
{"detail":"A credit application cannot be decided by the person who submitted it","status":403,"title":"Forbidden"}
```

A missing role gives 403 with `"You do not have permission to perform this operation"`.

**409 already decided**

```json
{"detail":"Cannot change credit application status from APPROVED to REJECTED","status":409,"title":"Conflict"}
```

A concurrent modification gives 409 with `"Credit application was modified concurrently, retry"`.

**422 and 503** come from the VAT check ([integration](integration-vat-registry.md)). They have no `errors`; the details are fixed strings in `VatRegistryVerifier` (these two bodies are built from the code, not from a live call):

```json
{"detail":"Company is not an active VAT payer","status":422,"title":"Unprocessable Content"}
```

```json
{"detail":"VAT registry is not available","status":503,"title":"Service Unavailable"}
```

**401** has `"Authentication is required"`. It carries `WWW-Authenticate: Basic realm="corporate-credit"` unless the request has `X-Requested-With: XMLHttpRequest` ([security](security.md#basic-authentication-and-the-browser)).

## curl examples

Demo accounts: `analyst`/`analyst123`, `approver`/`approver123`, `senior`/`senior123`.

```bash
# submit (ANALYST)
curl -i -u analyst:analyst123 -H 'Content-Type: application/json' \
  -d '{"companyName":"Acme Sp. z o.o.","taxId":"3245174504","amount":250000.50,"currency":"PLN","termMonths":36}' \
  http://localhost:8080/api/v1/credit-applications

# list approved, biggest amount first
curl -u analyst:analyst123 'http://localhost:8080/api/v1/credit-applications?status=APPROVED&sort=amount,desc&size=10'

# approve (APPROVER)
curl -u approver:approver123 -H 'Content-Type: application/json' -d '{"decision":"APPROVE"}' \
  http://localhost:8080/api/v1/credit-applications/<id>/decision

# reject with a reason
curl -u approver:approver123 -H 'Content-Type: application/json' \
  -d '{"decision":"REJECT","reason":"Insufficient collateral"}' \
  http://localhost:8080/api/v1/credit-applications/<id>/decision
```

With the VAT check enabled, the tax id must be an active VAT payer in the MF registry; start the backend with `CREDIT_VAT_REGISTRY_ENABLED=false` to try the API offline ([operations](operations.md)).

## Regenerating the contract

```bash
cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true
```

Without `-Dopenapi.update=true` the test fails when `docs/api/openapi.yaml` differs from `/v3/api-docs.yaml` and prints this command.
