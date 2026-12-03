# 0002. `@Retryable` from Spring Framework 7

- Status: accepted (CREDIT_6, 2026-12-03)

## Context

The MF API can time out or answer 5xx. A short outage should not reject an application, and the API should not flood the MF.

## Decision

`VatRegistryGateway.search` uses `@Retryable` and `@ConcurrencyLimit` from `org.springframework.resilience.annotation`, enabled by `@EnableResilientMethods` in `VatRegistryConfiguration`. All values come from properties through placeholders: `credit.vat-registry.retry.max-retries` (2), `retry.delay` (200ms), `retry.multiplier` (2) and `concurrency-limit` (5). Only `ResourceAccessException` and `HttpServerErrorException` are retried. `VatRegistryRetryLogger` listens to `MethodRetryEvent` and logs each failed attempt without the NIP.

## Consequences

- 3 attempts by default; a request to a failing MF takes the sum of the attempts and delays before the 503.
- 4xx answers and a missing subject are never retried.
- Retry settings are not in `VatRegistryProperties`; they are read by the annotation placeholders.
- No circuit breaker: every request tries the MF again.
- Tests cover success after two failures, exhaustion after exactly three calls, timeouts and the limit (`VatRegistryVerifierTest`).

## Alternatives

- Spring Retry or Resilience4j: not used; neither is in `pom.xml`.

TODO: verify the original motivation; the repository records the choice, not the reasons for it.
