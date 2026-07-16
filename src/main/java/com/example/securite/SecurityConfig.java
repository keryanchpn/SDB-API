package com.example.securite;

import com.example.common.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.Assert;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
        http
                // Les routes API utilisent Basic Auth ; les autres routes gardent CSRF actif.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/profil.html", "/actuator/health", "/actuator/info",
                                "/actuator/prometheus", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/community/posts").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .httpBasic(Customizer.withDefaults())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                writeSecurityError(request, response, objectMapper, 401,
                                        "Unauthorized", "Une authentification est requise"))
                        .accessDeniedHandler((request, response, exception) ->
                                writeSecurityError(request, response, objectMapper, 403,
                                        "Forbidden", "Les droits nécessaires sont insuffisants")));

        return http.build();
    }

    private void writeSecurityError(HttpServletRequest request, HttpServletResponse response,
                                    ObjectMapper objectMapper, int status, String error,
                                    String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), new ApiError(
                Instant.now(), status, error, message, request.getRequestURI(), Map.of()));
    }

    @Bean
    public UserDetailsService userDetailsService(SecurityProperties properties,
                                                 PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                buildUser(properties.getUserUsername(), properties.getUserPassword(), "USER", encoder),
                buildUser(properties.getAdminUsername(), properties.getAdminPassword(), "ADMIN", encoder),
                buildUser(properties.getMonitorUsername(), properties.getMonitorPassword(), "MONITORING", encoder));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private UserDetails buildUser(String username, String password, String role, PasswordEncoder encoder) {
        Assert.hasText(username, "Un identifiant de sécurité doit être configuré");
        Assert.hasText(password, "Un mot de passe de sécurité doit être configuré via l'environnement");
        return User.withUsername(username)
                .password(encoder.encode(password))
                .roles(role)
                .build();
    }
}
