package com.autobots.catalogoservice.seguranca;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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
                .requestMatchers("/api/mercadorias/count").authenticated()
                .requestMatchers("/api/servicos/count").authenticated()
                .requestMatchers("/api/empresas/*/mercadorias/count").authenticated()
                .requestMatchers("/api/empresas/*/servicos/count").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/mercadorias/interno/*/estoque").permitAll()
                .requestMatchers(HttpMethod.PATCH, "/api/mercadorias/*/estoque")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/mercadorias/*/empresa")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/servicos/*/empresa")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/empresas/*/mercadorias/desassociar")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/empresas/*/servicos/desassociar")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/empresas/*/mercadorias").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/empresas/*/mercadorias/*").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/empresas/*/servicos").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/empresas/*/servicos/*").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/empresas/*/mercadorias/*").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/empresas/*/servicos/*").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/mercadorias/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PUT, "/api/mercadorias/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/mercadorias/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.POST, "/api/servicos/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.PUT, "/api/servicos/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/servicos/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.GET, "/api/mercadorias/**").hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(HttpMethod.GET, "/api/servicos/**").hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
                .requestMatchers(HttpMethod.GET, "/api/empresas/**").hasAnyRole("ADMIN", "GERENTE", "VENDEDOR")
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
