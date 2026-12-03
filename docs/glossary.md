# Glossary

| Polish | English | Meaning in this project |
|---|---|---|
| wniosek kredytowy | credit application | the main record, see [domain](domain.md) |
| NIP | tax id (`taxId`) | 10-digit Polish tax identification number of the company |
| Biała lista podatników VAT | VAT white list | MF registry used to verify the company ([integration](integration-vat-registry.md)) |
| MF (Ministerstwo Finansów) | Ministry of Finance | operator of the white list |
| czynny podatnik VAT | active VAT payer | `statusVat` equals `Czynny` |
| zwolniony | exempt | `statusVat` `Zwolniony`, rejected by the check |
| analityk | analyst | role `ANALYST`, submits applications |
| zatwierdzający | approver | role `APPROVER`, decides applications |
| zasada czterech oczu | four eyes rule | the submitter cannot decide the same application |
| decyzja | decision | `APPROVE` or `REJECT` |
| zatwierdzony / odrzucony / złożony | approved / rejected / submitted | statuses `APPROVED`, `REJECTED`, `SUBMITTED` |
| powód odrzucenia | rejection reason | `decisionReason`, required for `REJECT` |
| kwota, waluta, okres | amount, currency, term | `amount`, `currency` (`PLN`, `EUR`), `termMonths` |
| blokada optymistyczna | optimistic locking | `@Version`, conflict gives 409 |
| ProblemDetail | ProblemDetail | `application/problem+json` error body used for all errors |
| lista wniosków | application list | paginated, filterable, sortable endpoint |
| strażnik (guard) | route guard | `authGuard`, `roleGuard` in the frontend |
