package pl.dchmiela.corporatecredit.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
class OpenApiSnapshotTest {

    private static final String API_DOCS_YAML_PATH = "/v3/api-docs.yaml";
    private static final Path SNAPSHOT = Path.of("..", "docs", "api", "openapi.yaml");
    private static final String UPDATE_PROPERTY = "openapi.update";
    private static final String REGENERATE_COMMAND =
            "cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -D" + UPDATE_PROPERTY + "=true";
    private static final String LOGIN = "analyst";
    private static final String ROLE = "ANALYST";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void snapshotMatchesTheCurrentApi() throws Exception {
        String current = mockMvc.perform(get(API_DOCS_YAML_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        if (Boolean.getBoolean(UPDATE_PROPERTY)) {
            Files.writeString(SNAPSHOT, current, StandardCharsets.UTF_8);
        }

        String stored = Files.readString(SNAPSHOT, StandardCharsets.UTF_8);

        assertThat(stored)
                .as("docs/api/openapi.yaml is out of date, regenerate it with: %s", REGENERATE_COMMAND)
                .isEqualTo(current);
    }
}
