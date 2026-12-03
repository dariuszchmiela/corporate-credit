package pl.dchmiela.corporatecredit.vatregistry;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.autoconfigure.service.HttpServiceClientPropertiesAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.service.HttpServiceClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

@ExtendWith(OutputCaptureExtension.class)
class VatRegistryVerifierTest {

    private static final String ACTIVE_NIP = "3245174504";
    private static final String EXEMPT_NIP = "2051545495";
    private static final String UNKNOWN_NIP = "7250018312";
    private static final String INVALID_NIP = "1234567890";
    private static final String SEARCH_PATH = "/api/search/nip/";
    private static final String DATE_PARAM = "date";
    private static final String CONTENT_TYPE = "Content-Type";
    private static final String JSON = "application/json";
    private static final String INVALID_NIP_BODY = "{\"message\":\"Nieprawidłowy NIP.\",\"code\":\"WL-115\"}";
    private static final String SCENARIO = "retries";
    private static final String SECOND_ATTEMPT = "second";
    private static final String THIRD_ATTEMPT = "third";

    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final Instant WARSAW_NEXT_DAY = Instant.parse("2026-12-02T23:30:00Z");
    private static final String WARSAW_ZONE = "Europe/Warsaw";
    private static final String UTC_ZONE = "UTC";
    private static final String DATE_ON_WARSAW_SIDE = "2026-12-03";
    private static final String DATE_ON_UTC_SIDE = "2026-12-02";

    private static final String MAX_RETRIES = "2";
    private static final int EXPECTED_ATTEMPTS = 3;
    private static final String RETRY_DELAY = "10ms";
    private static final String RETRY_MULTIPLIER = "2";
    private static final String CONCURRENCY_LIMIT = "5";
    private static final String READ_TIMEOUT = "5s";
    private static final String SHORT_READ_TIMEOUT = "300ms";
    private static final int SLOW_RESPONSE_MILLIS = 2000;
    private static final int CONCURRENT_RESPONSE_MILLIS = 400;
    private static final long SERIALIZED_CALLS_MIN_MILLIS = 700;

    private static WireMockServer wireMock;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @AfterEach
    void resetWireMock() {
        wireMock.resetAll();
    }

    @Test
    void activeTaxpayerPassesAndRegistryIsCalledOnceWithNipAndDate() {
        stubJson(ACTIVE_NIP, "vatregistry/search-active.json");

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);

            wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP))
                    .withQueryParam(DATE_PARAM, equalTo(DATE_ON_WARSAW_SIDE)));
        });
    }

    @Test
    void unknownTaxpayerIsRejectedWithoutRetry() {
        stubJson(UNKNOWN_NIP, "vatregistry/search-unknown.json");

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(UNKNOWN_NIP))
                    .isInstanceOf(VatVerificationException.class);

            wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_PATH + UNKNOWN_NIP)));
        });
    }

    @Test
    void exemptTaxpayerIsRejectedWithoutRetry() {
        stubJson(EXEMPT_NIP, "vatregistry/search-exempt.json");

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(EXEMPT_NIP))
                    .isInstanceOf(VatVerificationException.class);

            wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_PATH + EXEMPT_NIP)));
        });
    }

    @Test
    void badRequestIsRejectedAsNotActiveWithoutRetry() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + INVALID_NIP)).willReturn(aResponse()
                .withStatus(400).withHeader(CONTENT_TYPE, JSON).withBody(INVALID_NIP_BODY)));

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(INVALID_NIP))
                    .isInstanceOf(VatVerificationException.class);

            wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_PATH + INVALID_NIP)));
        });
    }

    @Test
    void succeedsAfterTwoServerErrors() {
        stubScenarioStep(Scenario.STARTED, SECOND_ATTEMPT, aResponse().withStatus(500));
        stubScenarioStep(SECOND_ATTEMPT, THIRD_ATTEMPT, aResponse().withStatus(500));
        stubScenarioStep(THIRD_ATTEMPT, THIRD_ATTEMPT, aResponse()
                .withStatus(200).withHeader(CONTENT_TYPE, JSON).withBody(readResource("vatregistry/search-active.json")));

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatCode(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                    .doesNotThrowAnyException();

            wireMock.verify(EXPECTED_ATTEMPTS, getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)));
        });
    }

    @Test
    void threeServerErrorsGiveUnavailableAfterExactlyThreeCalls() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse().withStatus(500)));

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                    .isInstanceOf(VatRegistryUnavailableException.class);

            wireMock.verify(EXPECTED_ATTEMPTS, getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)));
        });
    }

    @Test
    void timeoutIsRetriedAndThenGivesUnavailable() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse()
                .withStatus(200).withFixedDelay(SLOW_RESPONSE_MILLIS)));

        runner(NOW, WARSAW_ZONE, SHORT_READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                    .isInstanceOf(VatRegistryUnavailableException.class);

            wireMock.verify(EXPECTED_ATTEMPTS, getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)));
        });
    }

    @Test
    void zoneFromPropertiesDecidesTheDateAtTheDayBoundary() {
        stubJson(ACTIVE_NIP, "vatregistry/search-active.json");

        runner(WARSAW_NEXT_DAY, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);
            wireMock.verify(getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP))
                    .withQueryParam(DATE_PARAM, equalTo(DATE_ON_WARSAW_SIDE)));
        });
        wireMock.resetRequests();
        runner(WARSAW_NEXT_DAY, UTC_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context -> {
            context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);
            wireMock.verify(getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP))
                    .withQueryParam(DATE_PARAM, equalTo(DATE_ON_UTC_SIDE)));
        });
    }

    @Test
    void everyAttemptIsLoggedAsWarnWithNumberAndWithoutNip(CapturedOutput output) {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse().withStatus(500)));

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                        .isInstanceOf(VatRegistryUnavailableException.class));

        assertThat(output.getOut())
                .contains("WARN")
                .contains("failed on attempt 1: HTTP 500")
                .contains("failed on attempt 2: HTTP 500")
                .contains("failed on attempt 3: HTTP 500")
                .contains("given up after 3 attempt(s)")
                .doesNotContain(ACTIVE_NIP);
    }

    @Test
    void concurrencyLimitSerializesParallelCalls() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse()
                .withStatus(200).withHeader(CONTENT_TYPE, JSON)
                .withBody(readResource("vatregistry/search-active.json"))
                .withFixedDelay(CONCURRENT_RESPONSE_MILLIS)));

        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, "1").run(context -> {
            VatRegistryVerifier verifier = context.getBean(VatRegistryVerifier.class);
            long start = System.nanoTime();

            CompletableFuture<Void> first = CompletableFuture.runAsync(() -> verifier.verify(ACTIVE_NIP));
            CompletableFuture<Void> second = CompletableFuture.runAsync(() -> verifier.verify(ACTIVE_NIP));
            CompletableFuture.allOf(first, second).join();

            assertThat(Duration.ofNanos(System.nanoTime() - start).toMillis())
                    .isGreaterThanOrEqualTo(SERIALIZED_CALLS_MIN_MILLIS);
        });
    }

    @Test
    void disabledVerificationDoesNotCallRegistry() {
        runner(NOW, WARSAW_ZONE, READ_TIMEOUT, CONCURRENCY_LIMIT).withPropertyValues("credit.vat-registry.enabled=false")
                .run(context -> {
                    context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);

                    assertThat(wireMock.getAllServeEvents()).isEmpty();
                });
    }

    private ApplicationContextRunner runner(Instant now, String zone, String readTimeout, String concurrencyLimit) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        HttpServiceClientPropertiesAutoConfiguration.class,
                        RestClientAutoConfiguration.class,
                        HttpServiceClientAutoConfiguration.class))
                .withUserConfiguration(TestConfiguration.class)
                .withBean(Clock.class, () -> Clock.fixed(now, ZoneOffset.UTC))
                .withPropertyValues(
                        "credit.vat-registry.base-url=" + wireMock.baseUrl() + "/api",
                        "credit.vat-registry.zone=" + zone,
                        "credit.vat-registry.connect-timeout=2s",
                        "credit.vat-registry.read-timeout=" + readTimeout,
                        "credit.vat-registry.retry.max-retries=" + MAX_RETRIES,
                        "credit.vat-registry.retry.delay=" + RETRY_DELAY,
                        "credit.vat-registry.retry.multiplier=" + RETRY_MULTIPLIER,
                        "credit.vat-registry.concurrency-limit=" + concurrencyLimit);
    }

    private void stubJson(String nip, String resource) {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + nip)).willReturn(aResponse()
                .withStatus(200)
                .withHeader(CONTENT_TYPE, JSON)
                .withBody(readResource(resource))));
    }

    private void stubScenarioStep(String requiredState, String nextState, ResponseDefinitionBuilder response) {
        MappingBuilder mapping = get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP))
                .inScenario(SCENARIO)
                .whenScenarioStateIs(requiredState)
                .willSetStateTo(nextState)
                .willReturn(response);
        wireMock.stubFor(mapping);
    }

    private static String readResource(String path) {
        try (InputStream stream = VatRegistryVerifierTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Configuration
    @EnableConfigurationProperties(VatRegistryProperties.class)
    @Import({
            VatRegistryConfiguration.class,
            VatRegistryGateway.class,
            VatRegistryRetryLogger.class,
            VatRegistryVerifier.class
    })
    static class TestConfiguration {

        @Bean
        static PropertySourcesPlaceholderConfigurer placeholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }
    }
}
