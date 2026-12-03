# Integration: MF VAT white list

Before a new application is stored, the API checks that the company is an active VAT payer in the Ministry of Finance white list (Biała lista podatników VAT).

## Call

| Item | Value | Source |
|---|---|---|
| Base URL | `https://wykazpodatnikowvat.mf.gov.pl/api` | `credit.vat-registry.base-url` |
| Request | `GET /search/nip/{nip}?date=yyyy-MM-dd` | `VatRegistryClient` |
| Date | today in `Europe/Warsaw` | `credit.vat-registry.zone` and the injected `Clock` |
| Timeouts | connect 2s, read 5s | `credit.vat-registry.connect-timeout`, `read-timeout` |
| Client | HTTP Service Client (`@HttpExchange`) on the JDK `HttpClient` | `VatRegistryConfiguration` ([ADR 0001](adr/0001-http-service-client-instead-of-feign.md)) |

Only `result.subject.statusVat` is read; other fields are ignored (`@JsonIgnoreProperties(ignoreUnknown = true)`). The date is computed in the configured zone: the test `zoneFromPropertiesDecidesTheDateAtTheDayBoundary` shows 23:30 UTC on 2 December is 3 December in Warsaw.

## Mapping to API responses

| MF outcome | Result |
|---|---|
| `statusVat` is `Czynny` | verification passes |
| other status (for example `Zwolniony`), no subject | 422 "Company is not an active VAT payer", no retry |
| HTTP 400 (invalid NIP) | 422 "Company is not an active VAT payer", no retry |
| other HTTP error, timeout, I/O error, after the retries | 503 "VAT registry is not available" |

## Retry and concurrency

`VatRegistryGateway.search` is annotated with `@Retryable` ([ADR 0002](adr/0002-retryable-from-spring-framework-7.md)) and `@ConcurrencyLimit`.

| Property | Value | Meaning |
|---|---|---|
| `credit.vat-registry.retry.max-retries` | 2 | retries after the first attempt, so 3 attempts |
| `credit.vat-registry.retry.delay` | 200ms | delay before the first retry |
| `credit.vat-registry.retry.multiplier` | 2 | delay multiplier between retries |
| `credit.vat-registry.concurrency-limit` | 5 | parallel calls to the MF |

Only `ResourceAccessException` (timeouts, I/O) and `HttpServerErrorException` (5xx) are retried; 4xx and a missing subject are not. Every failed attempt is logged at WARN with its number and the HTTP status or exception name, never with the NIP; `VatRegistryRetryLogger` logs "given up after N attempt(s)" at the end.

## Switching it off

`credit.vat-registry.enabled=false` (environment variable `CREDIT_VAT_REGISTRY_ENABLED=false`) makes `VatRegistryVerifier.verify` return immediately. The integration tests that need a database set it.

## Environments

The configuration holds the production URL. The commit message of CREDIT_5 records the MF test environment as `https://wykazpodatnikowvat-test.mf.gov.pl/api` (same paths) and says the endpoint was verified there; the test environment URL is not in any file of the repository.

## Test tax ids

`VatRegistryVerifierTest` runs against WireMock with fixtures in `backend/src/test/resources/vatregistry/`:

| NIP | Fixture | `statusVat` |
|---|---|---|
| `3245174504` | `search-active.json` | `Czynny` |
| `2051545495` | `search-exempt.json` | `Zwolniony` |
| `7250018312` | `search-unknown.json` | no subject |
| `1234567890` | stubbed as HTTP 400 `WL-115` "Nieprawidłowy NIP." | not applicable |

- TODO: verify whether these NIPs are published MF test data or only invented fixtures.
- TODO: verify the daily request limit of the MF API; no limit is configured or documented in the repository.
