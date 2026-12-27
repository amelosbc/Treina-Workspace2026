package com.amelosbc.taskmanager.infrastructure.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final DevMockAuthFilter devMockAuthFilter;

    private final boolean devProfileActive;

    public SecurityConfig(
            @Autowired(required = false) DevMockAuthFilter devMockAuthFilter,
            Environment environment
    ) {
        this.devMockAuthFilter = devMockAuthFilter;
        this.devProfileActive = environment.acceptsProfiles(Profiles.of("dev"));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**")
                .disable()
            )
            .headers(headers -> {
                // O H2 Console usa frames da mesma origem; fora do dev o padrão (negar) permanece.
                if (devProfileActive) {
                    headers.frameOptions(frame -> frame.sameOrigin());
                }
            })
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            )
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/api-docs/**",
                    "/v3/api-docs/**"
                ).permitAll();
                // O console do banco só é público no perfil dev (ADR-0001, ADR-0003).
                if (devProfileActive) {
                    auth.requestMatchers("/h2-console/**").permitAll();
                }
                auth.anyRequest().authenticated();
            });

        if (devMockAuthFilter != null) {
            http.addFilterBefore(devMockAuthFilter, UsernamePasswordAuthenticationFilter.class);
        }

        return http.build();
    }
}
