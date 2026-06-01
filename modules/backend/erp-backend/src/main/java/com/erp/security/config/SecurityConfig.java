package com.erp.security.config;

import com.erp.security.exception.CustomAccessDeniedHandler;
import com.erp.security.exception.JwtAuthenticationEntryPoint;
import com.erp.security.filter.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.context.annotation.Profile;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@Profile("!test")
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final CustomAccessDeniedHandler customAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(customAccessDeniedHandler))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/pos/**").hasAnyRole("PHARMACIST", "GENERAL_MANAGER", "ADMIN")
                        .requestMatchers("/api/inventory/pos-products/**")
                        .hasAnyRole("PHARMACIST", "INVENTORY_MANAGER", "GENERAL_MANAGER", "ADMIN")
                        .requestMatchers("/api/warehouse/**").hasAnyRole("WAREHOUSE_CLERK", "GENERAL_MANAGER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/inventory/locations").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/inventory/products/lookup").authenticated()
                        .requestMatchers("/api/inventory/**")
                        .hasAnyRole("INVENTORY_MANAGER", "GENERAL_MANAGER", "ADMIN")
                        .requestMatchers("/api/purchases/**")
                        .hasAnyRole("PURCHASES_OFFICER", "GENERAL_MANAGER", "ADMIN")
                        .requestMatchers("/api/finance/**")
                        .hasAnyRole("FINANCIAL_MANAGER", "GENERAL_MANAGER", "ADMIN")
                        .anyRequest().authenticated());

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
