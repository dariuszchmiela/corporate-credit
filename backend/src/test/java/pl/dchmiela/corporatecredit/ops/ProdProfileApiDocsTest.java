package pl.dchmiela.corporatecredit.ops;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
@ActiveProfiles("prod")
class ProdProfileApiDocsTest {

    private static final String LOGIN = "analyst";
    private static final String ROLE = "ANALYST";
    private static final String API_DOCS_PATH = "/v3/api-docs";
    private static final String SWAGGER_UI_PATH = "/swagger-ui/index.html";
    private static final String LIVENESS_PATH = "/actuator/health/liveness";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsAreNotAvailable() throws Exception {
        mockMvc.perform(get(API_DOCS_PATH).with(user(LOGIN).roles(ROLE))).andExpect(status().isNotFound());
    }

    @Test
    void swaggerUiIsNotAvailable() throws Exception {
        mockMvc.perform(get(SWAGGER_UI_PATH).with(user(LOGIN).roles(ROLE))).andExpect(status().isNotFound());
    }

    @Test
    void actuatorStaysAvailable() throws Exception {
        mockMvc.perform(get(LIVENESS_PATH)).andExpect(status().isOk());
    }
}
