package pl.dchmiela.corporatecredit.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CurrentUserController.class)
@Import(SecurityConfiguration.class)
@EnableConfigurationProperties(CreditSecurityProperties.class)
class CurrentUserControllerTest {

    private static final String ME_PATH = "/api/v1/me";
    private static final String SENIOR = "senior";
    private static final String SENIOR_PASSWORD = "senior123";
    private static final String ANALYST = "analyst";
    private static final String ANALYST_PASSWORD = "analyst123";
    private static final String WRONG_PASSWORD = "wrong";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsLoginAndRolesWithoutPrefix() throws Exception {
        mockMvc.perform(get(ME_PATH).with(httpBasic(SENIOR, SENIOR_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(SENIOR))
                .andExpect(jsonPath("$.roles.length()").value(2))
                .andExpect(jsonPath("$.roles[?(@=='ANALYST')]").exists())
                .andExpect(jsonPath("$.roles[?(@=='APPROVER')]").exists());
    }

    @Test
    void returnsOnlyTheRolesOfTheUser() throws Exception {
        mockMvc.perform(get(ME_PATH).with(httpBasic(ANALYST, ANALYST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("ANALYST"));
    }

    @Test
    void returns401ProblemDetailWithoutLogin() throws Exception {
        mockMvc.perform(get(ME_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returns401ProblemDetailForWrongPassword() throws Exception {
        mockMvc.perform(get(ME_PATH).with(httpBasic(ANALYST, WRONG_PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
