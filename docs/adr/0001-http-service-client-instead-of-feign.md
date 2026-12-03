# 0001. HTTP Service Client instead of Feign

- Status: accepted (CREDIT_5, 2026-12-03)

## Context

The API must call the MF VAT white list ([integration](../integration-vat-registry.md)). The project is on Spring Boot 4.2 / Spring Framework 7 and its `pom.xml` has `spring-boot-starter-restclient`.

## Decision

`VatRegistryClient` is an interface with `@HttpExchange("/search/nip")` and `@GetExchange("/{nip}")`. It is registered with `@ImportHttpServices` in the group `vatregistry` and configured by a `RestClientHttpServiceGroupConfigurer` (base URL and a JDK `HttpClient` request factory with the configured timeouts), all in `VatRegistryConfiguration`.

## Consequences

- No dependency outside Spring Boot starters; there is no Spring Cloud in `pom.xml`.
- The client is a plain interface, wrapped by `VatRegistryGateway` for retry and concurrency limit.
- Errors surface as `RestClientException` subclasses, which `VatRegistryVerifier` maps to 422 or 503.
- Tests run the real client against WireMock through an `ApplicationContextRunner`.

## Alternatives

- Spring Cloud OpenFeign: not used.
- A hand-written `RestClient` call: not used.

TODO: verify the original motivation; the repository records the choice, not the reasons for it.
