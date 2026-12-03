package pl.dchmiela.corporatecredit.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class ActuatorAndApiDocsTest {

    private static final String LOGIN = "analyst";
    private static final String ROLE = "ANALYST";
    private static final String HEALTH_PATH = "/actuator/health";
    private static final String LIVENESS_PATH = "/actuator/health/liveness";
    private static final String READINESS_PATH = "/actuator/health/readiness";
    private static final String PROMETHEUS_PATH = "/actuator/prometheus";
    private static final String INFO_PATH = "/actuator/info";
    private static final String API_DOCS_PATH = "/v3/api-docs";
    private static final String LIST_PATH = "/api/v1/credit-applications";
    private static final String HTTP_SERVER_METRIC = "http_server_requests";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void livenessProbeIsUp() throws Exception {
        mockMvc.perform(get(LIVENESS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void readinessProbeIsUp() throws Exception {
        mockMvc.perform(get(READINESS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void prometheusExposesHttpServerRequestsMetric() throws Exception {
        mockMvc.perform(get(LIST_PATH).with(user(LOGIN).roles(ROLE))).andExpect(status().isOk());

        String scrape = mockMvc.perform(get(PROMETHEUS_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(scrape).contains(HTTP_SERVER_METRIC);
    }

    @Test
    void healthIsPublic() throws Exception {
        mockMvc.perform(get(HEALTH_PATH)).andExpect(status().isOk());
    }

    @Test
    void prometheusRequiresLogin() throws Exception {
        mockMvc.perform(get(PROMETHEUS_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void metricsRequireLogin() throws Exception {
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
    }

    @Test
    void apiDocsRequireLogin() throws Exception {
        mockMvc.perform(get(API_DOCS_PATH)).andExpect(status().isUnauthorized());
    }

    @Test
    void infoExposesBuildVersion() throws Exception {
        mockMvc.perform(get(INFO_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.build.version").isNotEmpty());
    }

    @Test
    void apiDocsDescribeCreditApplicationPathsWithConfiguredInfo() throws Exception {
        mockMvc.perform(get(API_DOCS_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications/{id}/decision']").exists())
                .andExpect(jsonPath("$.info.title").value("Corporate Credit API"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"));
    }

    @Test
    void createOperationDescribesProblemResponses() throws Exception {
        mockMvc.perform(get(API_DOCS_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications'].post.responses['422']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/credit-applications'].post.responses['503']").exists());
    }
}
