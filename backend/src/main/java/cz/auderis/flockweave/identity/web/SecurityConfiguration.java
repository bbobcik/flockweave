package cz.auderis.flockweave.identity.web;

import cz.auderis.flockweave.identity.OperatorRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Configures the local operator's browser session. */
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    /** Supplies a password encoder with versioned hashes. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Loads the one operator without disclosing whether it exists. */
    @Bean
    public UserDetailsService operatorDetails(OperatorRepository operators) {
        return username -> operators.findById(1)
                .filter(account -> "operator".equals(username))
                .map(account -> User.withUsername("operator").password(account.passwordHash())
                        .roles(account.temporary() ? "SETUP" : "ADMIN").build())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    /** Protects administration endpoints and leaves static assets available. */
    @Bean
    public SecurityFilterChain browserSecurity(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/api/operator").permitAll()
                .requestMatchers("/api/operator/password").hasRole("SETUP")
                .requestMatchers("/api/**", "/v3/api-docs/**", "/actuator/**").hasRole("ADMIN")
                .anyRequest().permitAll());
        http.formLogin(login -> login
                .successHandler((request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value()))
                .failureHandler((request, response, exception) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())));
        http.logout(logout -> logout.logoutSuccessHandler(
                (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value())));
        http.exceptionHandling(errors -> errors.authenticationEntryPoint(
                (request, response, exception) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())));
        return http.build();
    }
}
