package pl.dchmiela.corporatecredit;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresContainerConfiguration {

    private static final String POSTGRES_IMAGE = "docker.io/library/postgres:18";
    private static final String POSTGRES_COMPATIBLE_NAME = "postgres";

    @Bean
    @ServiceConnection
    public PostgreSQLContainer postgres() {
        DockerImageName image = DockerImageName.parse(POSTGRES_IMAGE)
                .asCompatibleSubstituteFor(POSTGRES_COMPATIBLE_NAME);
        return new PostgreSQLContainer(image);
    }
}
