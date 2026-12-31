package com.bajaj.office.employee.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/employee/claims/categories")
                            .hasAnyRole("EMPLOYEE", "HR", "ADMIN", "FINANCE_HEAD")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims")
                            .hasRole("EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/employee/claims", "/api/v1/employee/claims/**")
                            .hasAnyRole("EMPLOYEE", "HR", "ADMIN", "FINANCE_HEAD")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/approve-hr")
                            .hasRole("HR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/approve-admin")
                            .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/verify-manager")
                            .hasAnyRole("HR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/verify-finance")
                            .hasRole("FINANCE_HEAD")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/approve")
                            .hasRole("FINANCE_HEAD")
                        .requestMatchers(HttpMethod.POST, "/api/v1/employee/claims/*/pay")
                            .hasRole("FINANCE_HEAD")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/employee/claims/*")
                            .hasAnyRole("EMPLOYEE", "FINANCE_HEAD")
                        .requestMatchers(HttpMethod.GET, "/api/v1/employee/reports/**")
                            .hasAnyRole("EMPLOYEE", "HR", "ADMIN", "FINANCE_HEAD")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
