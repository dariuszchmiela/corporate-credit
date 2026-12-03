package pl.dchmiela.corporatecredit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresContainerConfiguration.class)
class CorporateCreditApplicationTests {

    @Test
    void contextLoads() {
    }
}
