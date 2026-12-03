# 0004. Own `PageResponse` instead of exposing Spring Data `Page`

- Status: accepted (CREDIT_7, 2026-12-03)

## Context

`GET /api/v1/credit-applications` needs pagination, a status filter and sorting.

## Decision

The service and the controller never see Spring Data types. `CreditApplicationRepository.search(CreditApplicationQuery)` returns the domain-level `PageResult`; `Pageable` and `Page` are used only inside `JpaCreditApplicationRepository`. The controller returns `PageResponse` (`content`, `page`, `size`, `totalElements`, `totalPages`) built by `PageResponse.from`. Limits come from `credit.application.page.*`.

## Consequences

- The JSON shape is defined by this repository's record, and the frontend model `PageResponse<T>` mirrors it.
- Parameter rules (page, size, sort whitelist `createdAt` or `amount`) are enforced in the service and give 400 with an `errors` list.
- An `id` tie-breaker is added to every sort so paging is stable.
- Another store could replace the JPA repository without touching the controller.

## Alternatives

- Returning `Page` or `PagedModel`: not used.

TODO: verify the original motivation; the repository records the choice, not the reasons for it.
