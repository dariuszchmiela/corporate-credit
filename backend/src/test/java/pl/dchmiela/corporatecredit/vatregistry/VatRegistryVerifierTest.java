package pl.dchmiela.corporatecredit.vatregistry;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.autoconfigure.service.HttpServiceClientPropertiesAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.service.HttpServiceClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

class VatRegistryVerifierTest {

    private static final String ACTIVE_NIP = "3245174504";
    private static final String EXEMPT_NIP = "2051545495";
    private static final String UNKNOWN_NIP = "7250018312";
    private static final String INVALID_NIP = "1234567890";
    private static final String SEARCH_PATH = "/api/search/nip/";
    private static final String DATE_PARAM = "date";
    private static final String TODAY = "2026-12-03";
    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final String CONTENT_TYPE = "Content-Type";
    private static final String JSON = "application/json";
    private static final int RESPONSE_DELAY_MILLIS = 2000;
    private static final String READ_TIMEOUT = "300ms";
    private static final String INVALID_NIP_BODY = "{\"message\":\"Nieprawidłowy NIP.\",\"code\":\"WL-115\"}";

    private static WireMockServer wireMock;

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    HttpServiceClientPropertiesAutoConfiguration.class,
                    RestClientAutoConfiguration.class,
                    HttpServiceClientAutoConfiguration.class))
            .withUserConfiguration(TestConfiguration.class);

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
    void activeTaxpayerPassesAndRegistryIsCalledWithNipAndDate() {
        stubJson(ACTIVE_NIP, 200, "vatregistry/search-active.json");

        runner.withPropertyValues(properties()).run(context -> {
            context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);

            wireMock.verify(getRequestedFor(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP))
                    .withQueryParam(DATE_PARAM, equalTo(TODAY)));
        });
    }

    @Test
    void unknownTaxpayerIsRejected() {
        stubJson(UNKNOWN_NIP, 200, "vatregistry/search-unknown.json");

        runner.withPropertyValues(properties()).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(UNKNOWN_NIP))
                        .isInstanceOf(VatVerificationException.class));
    }

    @Test
    void exemptTaxpayerIsRejected() {
        stubJson(EXEMPT_NIP, 200, "vatregistry/search-exempt.json");

        runner.withPropertyValues(properties()).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(EXEMPT_NIP))
                        .isInstanceOf(VatVerificationException.class));
    }

    @Test
    void nipRejectedByRegistryAsInvalidIsTreatedAsNotActive() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + INVALID_NIP)).willReturn(aResponse()
                .withStatus(400).withHeader(CONTENT_TYPE, JSON).withBody(INVALID_NIP_BODY)));

        runner.withPropertyValues(properties()).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(INVALID_NIP))
                        .isInstanceOf(VatVerificationException.class));
    }

    @Test
    void slowRegistryCausesUnavailableException() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse()
                .withStatus(200).withFixedDelay(RESPONSE_DELAY_MILLIS)));

        runner.withPropertyValues(properties(READ_TIMEOUT)).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                        .isInstanceOf(VatRegistryUnavailableException.class));
    }

    @Test
    void serverErrorCausesUnavailableException() {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + ACTIVE_NIP)).willReturn(aResponse().withStatus(500)));

        runner.withPropertyValues(properties()).run(context ->
                assertThatThrownBy(() -> context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP))
                        .isInstanceOf(VatRegistryUnavailableException.class));
    }

    @Test
    void disabledVerificationDoesNotCallRegistry() {
        runner.withPropertyValues(properties()).withPropertyValues("credit.vat-registry.enabled=false")
                .run(context -> {
                    context.getBean(VatRegistryVerifier.class).verify(ACTIVE_NIP);

                    assertThat(wireMock.getAllServeEvents()).isEmpty();
                });
    }

    private void stubJson(String nip, int status, String resource) {
        wireMock.stubFor(get(urlPathEqualTo(SEARCH_PATH + nip)).willReturn(aResponse()
                .withStatus(status)
                .withHeader(CONTENT_TYPE, JSON)
                .withBody(readResource(resource))));
    }

    private String[] properties() {
        return properties("5s");
    }

    private String[] properties(String readTimeout) {
        return new String[] {
                "credit.vat-registry.base-url=" + wireMock.baseUrl() + "/api",
                "credit.vat-registry.connect-timeout=2s",
                "credit.vat-registry.read-timeout=" + readTimeout
        };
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
    @Import({VatRegistryConfiguration.class, VatRegistryVerifier.class})
    static class TestConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }
}
