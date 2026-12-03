package pl.dchmiela.corporatecredit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@Import(PostgresContainerConfiguration.class)
class CorporateCreditApplicationTests {

    @Test
    void contextLoads() {
    }
}
