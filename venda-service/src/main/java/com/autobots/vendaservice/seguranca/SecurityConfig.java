package com.autobots.vendaservice.seguranca;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private final JwtAuthorizationFilter jwtFilter;

    public SecurityConfig(JwtAuthorizationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                .requestMatchers("/api/vendas/interno/**").authenticated()
                .requestMatchers(org.springframework.http.HttpMethod.GET,
                        "/api/vendas/count",
                        "/api/vendas/existe",
                        "/api/vendas/mercadorias/*/count",
                        "/api/vendas/servicos/*/count").authenticated()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/vendas/**")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR", "CLIENTE")
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/empresas/*/vendas/**")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/empresas/*/veiculos")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/vendas")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/empresas/*/vendas")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/vendas/**")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/vendas/**")
                        .hasAnyRole("ADMIN", "GERENTE")
                .anyRequest().hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
            )
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler((req, res, ex) -> {
                    res.setStatus(HttpStatus.FORBIDDEN.value());
                    res.setContentType("application/json");
                    res.getWriter().write("{\"erro\":\"Acesso negado.\"}");
                }))
            .headers(h -> h.frameOptions(f -> f.disable()))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("*"));
        config.setAllowedMethods(List.of("*"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
