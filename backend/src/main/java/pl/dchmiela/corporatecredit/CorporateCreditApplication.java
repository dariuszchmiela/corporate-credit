package pl.dchmiela.corporatecredit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CorporateCreditApplication {

    public static void main(String[] args) {
        SpringApplication.run(CorporateCreditApplication.class, args);
    }
}
