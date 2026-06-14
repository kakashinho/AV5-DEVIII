package com.autobots.usuarioservice.seguranca;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                .requestMatchers("/interno/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/usuarios/me")
                        .hasAnyRole("ADMIN", "GERENTE", "VENDEDOR", "CLIENTE")
                .requestMatchers(HttpMethod.PUT, "/api/usuarios/*/empresa/*")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/usuarios/*/empresa")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers("/api/empresas/*/usuarios/count").authenticated()
                .requestMatchers("/api/empresas/*/usuarios/desassociar")
                        .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/telefones").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/emails").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/documentos").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/endereco").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/veiculos").hasAnyRole("ADMIN","GERENTE","VENDEDOR","CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}/credenciais").hasAnyRole("ADMIN","GERENTE")
                .requestMatchers(HttpMethod.DELETE, "/api/usuarios/{id}/credenciais/**").hasAnyRole("ADMIN","GERENTE")
                .requestMatchers(HttpMethod.GET, "/api/empresas/{id}/usuarios").hasAnyRole("ADMIN","GERENTE")
                .requestMatchers(HttpMethod.GET, "/api/empresas/{id}/usuarios/**").hasAnyRole("ADMIN","GERENTE","VENDEDOR")
                .anyRequest().hasAnyRole("ADMIN","GERENTE","VENDEDOR")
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
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("*"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
