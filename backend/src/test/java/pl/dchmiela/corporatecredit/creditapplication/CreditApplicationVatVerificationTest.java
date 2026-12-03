package pl.dchmiela.corporatecredit.creditapplication;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import pl.dchmiela.corporatecredit.security.CreditSecurityProperties;
import pl.dchmiela.corporatecredit.security.SecurityConfiguration;
import pl.dchmiela.corporatecredit.config.ClockConfig;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryUnavailableException;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryVerifier;
import pl.dchmiela.corporatecredit.vatregistry.VatVerificationException;

@WebMvcTest(CreditApplicationController.class)
@Import({CreditApplicationService.class, ClockConfig.class, SecurityConfiguration.class})
@EnableConfigurationProperties({CreditApplicationProperties.class, CreditSecurityProperties.class})
@WithMockUser(username = "analyst", roles = {"ANALYST", "APPROVER"})
class CreditApplicationVatVerificationTest {

    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final String TAX_ID = "1234567890";
    private static final String BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000,"currency":"PLN","termMonths":36}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VatRegistryVerifier vatRegistryVerifier;

    @MockitoBean
    private CreditApplicationRepository repository;

    @Test
    void activeTaxpayerIsSavedAndReturns201() throws Exception {
        when(repository.save(any(CreditApplication.class))).thenAnswer(call -> call.getArgument(0));

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());

        verify(vatRegistryVerifier).verify(TAX_ID);
        verify(repository).save(any(CreditApplication.class));
    }

    @Test
    void inactiveTaxpayerReturns422AndIsNotSaved() throws Exception {
        doThrow(new VatVerificationException("Company is not an active VAT payer"))
                .when(vatRegistryVerifier).verify(TAX_ID);

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));

        verify(repository, never()).save(any(CreditApplication.class));
    }

    @Test
    void unavailableRegistryReturns503AndIsNotSaved() throws Exception {
        doThrow(new VatRegistryUnavailableException("VAT registry is not available", new RuntimeException()))
                .when(vatRegistryVerifier).verify(TAX_ID);

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));

        verify(repository, never()).save(any(CreditApplication.class));
    }
}
