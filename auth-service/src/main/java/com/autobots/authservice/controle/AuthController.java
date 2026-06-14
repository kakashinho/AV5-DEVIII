package com.autobots.authservice.controle;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import com.autobots.authservice.dto.LoginResponse;
import com.autobots.authservice.seguranca.JwtService;
import com.autobots.authservice.seguranca.UserDetailsCodigoBarraImpl;
import com.autobots.authservice.seguranca.UserDetailsImpl;
import com.autobots.authservice.seguranca.UserDetailsServiceCodigoBarraImpl;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Value("${auth.self.url:http://localhost:8085}")
    private String authSelfUrl;

    @Value("${gateway.url:http://localhost:8080}")
    private String gatewayUrl;

    @Value("${servico.usuario.url}")
    private String usuarioUrl;

    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final UserDetailsServiceCodigoBarraImpl userDetailsServiceCodigoBarra;
    private final RestTemplate restTemplate;

    public AuthController(AuthenticationManager authManager,
                          JwtService jwtService,
                          UserDetailsServiceCodigoBarraImpl userDetailsServiceCodigoBarra,
                          RestTemplate restTemplate) {
        this.authManager = authManager;
        this.jwtService = jwtService;
        this.userDetailsServiceCodigoBarra = userDetailsServiceCodigoBarra;
        this.restTemplate = restTemplate;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String nomeUsuario = body.get("nomeUsuario");
        String senha = body.get("senha");
        try {
            Authentication authentication = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(nomeUsuario, senha));
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            String token = jwtService.gerarToken(userDetails);

            registrarUltimoAcesso(userDetails.getCredencialId());

            LoginResponse response = new LoginResponse();
            response.setToken(token);
            response.add(Link.of(authSelfUrl + "/auth/login").withSelfRel());
            response.add(Link.of(authSelfUrl + "/auth/validar").withRel("validar"));
            response.add(Link.of(gatewayUrl + "/api/usuarios").withRel("usuarios"));
            response.add(Link.of(gatewayUrl + "/api/empresas").withRel("empresas"));

            return ResponseEntity.ok(response);
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401).body(Map.of("erro", "Credenciais inválidas"));
        }
    }

    @PostMapping("/login/codigo-barra")
    public ResponseEntity<?> loginCodigoBarra(@RequestBody Map<String, Long> body) {
        Long codigo = body.get("codigo");
        if (codigo == null) {
            return ResponseEntity.status(400).body(Map.of("erro", "Campo 'codigo' é obrigatório"));
        }
        try {
            UserDetailsCodigoBarraImpl userDetails = userDetailsServiceCodigoBarra.loadUserByCodigo(codigo);
            if (!userDetails.isEnabled()) {
                return ResponseEntity.status(401).body(Map.of("erro", "Credencial desativada"));
            }
            String token = jwtService.gerarToken(userDetails);

            registrarUltimoAcesso(userDetails.getCredencialId());

            LoginResponse response = new LoginResponse();
            response.setToken(token);
            response.add(Link.of(authSelfUrl + "/auth/login/codigo-barra").withSelfRel());
            response.add(Link.of(authSelfUrl + "/auth/validar").withRel("validar"));
            response.add(Link.of(gatewayUrl + "/api/usuarios").withRel("usuarios"));
            response.add(Link.of(gatewayUrl + "/api/empresas").withRel("empresas"));

            return ResponseEntity.ok(response);
        } catch (org.springframework.security.core.userdetails.UsernameNotFoundException e) {
            return ResponseEntity.status(401).body(Map.of("erro", "Código de barras não encontrado"));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("erro", "Código de barras inválido"));
        }
    }

    @GetMapping("/validar")
    public ResponseEntity<?> validar(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("valido", false));
        }
        String token = authHeader.substring(7);
        try {
            if (!jwtService.validarTokenSemUserDetails(token)) {
                return ResponseEntity.status(401).body(Map.of("valido", false));
            }
            String subject = jwtService.extrairNomeUsuario(token);
            List<String> perfis = jwtService.extrairPerfis(token);
            return ResponseEntity.ok(Map.of("valido", true, "subject", subject, "perfis", perfis));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("valido", false));
        }
    }

    private void registrarUltimoAcesso(Long credencialId) {
        if (credencialId == null) {
            return;
        }
        try {
            restTemplate.put(usuarioUrl + "/interno/auth/credenciais/" + credencialId + "/ultimo-acesso", null);
        } catch (Exception e) {
            log.warn("Não foi possível registrar último acesso da credencial {}: {}", credencialId, e.getMessage());
        }
    }
}
