package pl.dchmiela.corporatecredit.security;

import static pl.dchmiela.corporatecredit.creditapplication.CreditApplicationController.BASE_PATH;
import static pl.dchmiela.corporatecredit.creditapplication.CreditApplicationController.DECISION_PATH;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.actuate.info.InfoEndpoint;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfiguration {

    private static final String API_PATTERN = BASE_PATH + "/**";
    private static final String API_ROOT_PATTERN = "/api/**";
    private static final String DECISION_PATTERN = BASE_PATH + DECISION_PATH;
    private static final String HANDLER_EXCEPTION_RESOLVER = "handlerExceptionResolver";

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier(HANDLER_EXCEPTION_RESOLVER) HandlerExceptionResolver resolver) {
        DelegatingProblemHandlers problemHandlers = new DelegatingProblemHandlers(resolver);
        http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // The API is stateless and authenticated by the Authorization header on every request, so there is no session cookie for a forged request to ride on.
                .csrf(csrf -> csrf.ignoringRequestMatchers(API_ROOT_PATTERN))
                .httpBasic(basic -> basic.authenticationEntryPoint(problemHandlers))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(problemHandlers)
                        .accessDeniedHandler(problemHandlers))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(EndpointRequest.to(HealthEndpoint.class, InfoEndpoint.class)).permitAll()
                        .requestMatchers(HttpMethod.POST, DECISION_PATTERN).hasRole(Role.APPROVER.name())
                        .requestMatchers(HttpMethod.POST, BASE_PATH).hasRole(Role.ANALYST.name())
                        .requestMatchers(HttpMethod.GET, API_PATTERN)
                                .hasAnyRole(Role.ANALYST.name(), Role.APPROVER.name())
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(CreditSecurityProperties properties) {
        List<UserDetails> users = properties.users().stream().map(this::toUserDetails).toList();
        return new InMemoryUserDetailsManager(users);
    }

    private UserDetails toUserDetails(CreditSecurityProperties.UserSettings settings) {
        return User.withUsername(settings.username())
                .password(settings.password())
                .roles(settings.roles().stream().map(Role::name).toArray(String[]::new))
                .build();
    }
}
