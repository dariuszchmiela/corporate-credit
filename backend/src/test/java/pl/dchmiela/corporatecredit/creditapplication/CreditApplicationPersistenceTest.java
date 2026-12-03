package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class CreditApplicationPersistenceTest {

    private static final String LOGIN = "analyst";
    private static final String ROLE = "ANALYST";
    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final String BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000.50,"currency":"EUR","termMonths":36}""";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getReturnsTheSameDataAsPostOnARealDatabase() throws Exception {
        MvcResult created = mockMvc.perform(post(BASE_PATH).with(user(LOGIN).roles(ROLE))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andReturn();
        String location = created.getResponse().getHeader(HttpHeaders.LOCATION);

        MvcResult fetched = mockMvc.perform(get(location).with(user(LOGIN).roles(ROLE))).andReturn();

        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        assertThat(fetched.getResponse().getStatus()).isEqualTo(200);
        assertThat(fetched.getResponse().getContentAsString())
                .isEqualTo(created.getResponse().getContentAsString());
    }
}
