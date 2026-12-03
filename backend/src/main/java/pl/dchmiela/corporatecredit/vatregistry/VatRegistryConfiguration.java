package pl.dchmiela.corporatecredit.vatregistry;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@EnableResilientMethods
@ImportHttpServices(group = VatRegistryConfiguration.GROUP, types = VatRegistryClient.class)
public class VatRegistryConfiguration {

    static final String GROUP = "vatregistry";

    @Bean
    public RestClientHttpServiceGroupConfigurer vatRegistryGroupConfigurer(VatRegistryProperties properties) {
        return groups -> groups.filterByName(GROUP).forEachClient((group, builder) -> builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(properties)));
    }

    private JdkClientHttpRequestFactory requestFactory(VatRegistryProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return requestFactory;
    }
}
