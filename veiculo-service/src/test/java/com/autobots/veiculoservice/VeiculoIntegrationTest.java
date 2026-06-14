package com.autobots.veiculoservice;

import java.util.Arrays;
import java.util.Date;
import java.util.Map;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VeiculoIntegrationTest {

    private static final String JWT_SECRET =
            "automanager-toyota-jwt-secret-key-seguranca-2024-256bits-min";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate rest;

    @MockBean
    private RestTemplate restTemplate;

    private String base() { return "http://localhost:" + port; }

    private String token(String username, String... roles) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes());
        return Jwts.builder()
                .subject(username)
                .claim("roles", Arrays.asList(roles))
                .expiration(new Date(System.currentTimeMillis() + 86400000L))
                .signWith(key)
                .compact();
    }

    private HttpHeaders adminHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("admin", "ROLE_ADMIN"));
        return h;
    }

    private HttpHeaders gerenteHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("gerente", "ROLE_GERENTE"));
        return h;
    }

    private HttpHeaders vendedorHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("vendedor", "ROLE_VENDEDOR"));
        return h;
    }

    private HttpHeaders clienteHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("cliente", "ROLE_CLIENTE"));
        return h;
    }

    private static Long veiculoId;
    private static Long veiculoComProprietarioId;
    private static String placaUnica;
    private static final String RUN = String.valueOf(System.currentTimeMillis() % 10000);

    @Test @Order(1)
    @DisplayName("A1: GET /api/veiculos sem token → 401")
    void semToken_401() {
        ResponseEntity<String> r = rest.getForEntity(base() + "/api/veiculos", String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test @Order(2)
    @DisplayName("A2: CLIENTE pode listar veículos → 200")
    void cliente_listaVeiculos_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(3)
    @DisplayName("A3: VENDEDOR pode criar veículo → 201")
    void vendedor_criaVeiculo_201() {
        when(restTemplate.getForObject(contains("/api/usuarios/"), eq(Map.class)))
                .thenReturn(Map.of("id", 1L, "nome", "Mock User"));
        placaUnica = "TST" + RUN;
        String body = String.format(
                "{\"tipo\":\"HATCH\",\"modelo\":\"Yaris\",\"placa\":\"%s\",\"proprietarioId\":1}",
                placaUnica);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test @Order(10)
    @DisplayName("B1: ADMIN cria veículo sem proprietário → 201 + _links")
    void admin_criaVeiculoSemDono_201() {
        String placa = "ADM" + RUN;
        String body = String.format(
                "{\"tipo\":\"SUV\",\"modelo\":\"RAV4\",\"placa\":\"%s\"}", placa);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).containsKey("_links");
        veiculoId = extractId(r.getBody());
        assertThat(veiculoId).isNotNull();
    }

    @Test @Order(11)
    @DisplayName("B2: ADMIN cria veículo COM proprietário → 201")
    void admin_criaVeiculoComDono_201() {
        when(restTemplate.getForObject(contains("/api/usuarios/"), eq(Map.class)))
                .thenReturn(Map.of("id", 5L, "nome", "Mock Dono"));
        String placa = "COM" + RUN;
        String body = String.format(
                "{\"tipo\":\"SEDA\",\"modelo\":\"Corolla\",\"placa\":\"%s\",\"proprietarioId\":5}", placa);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        veiculoComProprietarioId = extractId(r.getBody());
    }

    @Test @Order(12)
    @DisplayName("B3: ADMIN busca veículo por ID → 200 + _links")
    void admin_buscaVeiculo_200() {
        Assumptions.assumeTrue(veiculoId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(13)
    @DisplayName("B4: Veículo inexistente → 404")
    void veiculoInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos/999999", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(14)
    @DisplayName("B5: PUT veículo atualiza modelo → 200")
    void admin_atualizaModelo_200() {
        Assumptions.assumeTrue(veiculoId != null);
        when(restTemplate.getForObject(contains("existe"), eq(Map.class)))
                .thenReturn(Map.of("existe", false));
        String body = "{\"modelo\":\"RAV4 XS\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(20)
    @DisplayName("C1: Placa duplicada → 409 (regra 44)")
    void placaDuplicada_409() {
        Assumptions.assumeTrue(veiculoId != null);
        ResponseEntity<Map> get = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        String placa = extractPlaca(get.getBody());

        String body = String.format(
                "{\"tipo\":\"PICKUP\",\"modelo\":\"Hilux\",\"placa\":\"%s\"}", placa);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(21)
    @DisplayName("C2: PUT com placa conflitante → 409 (regra 45)")
    void atualizarPlacaConflitante_409() {
        Assumptions.assumeTrue(veiculoComProprietarioId != null && veiculoId != null);
        ResponseEntity<Map> get = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        String placaExistente = extractPlaca(get.getBody());

        when(restTemplate.getForObject(contains("existe"), eq(Map.class)))
                .thenReturn(Map.of("existe", false));
        String body = String.format("{\"placa\":\"%s\"}", placaExistente);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoComProprietarioId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(30)
    @DisplayName("D1: DELETE veículo com proprietário → 409 (regra 42)")
    void delete_comProprietario_409() {
        Assumptions.assumeTrue(veiculoComProprietarioId != null);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoComProprietarioId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(31)
    @DisplayName("D2: DELETE veículo sem proprietário, com vendas → 409 (regra 43)")
    void delete_comVendas_409() {
        Assumptions.assumeTrue(veiculoId != null);
        when(restTemplate.getForObject(contains("count"), eq(Map.class)))
                .thenReturn(Map.of("count", 1L));
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(32)
    @DisplayName("D3: DELETE veículo sem proprietário e sem vendas → 204")
    void delete_semRestricoes_204() {
        String body = "{\"tipo\":\"SW\",\"modelo\":\"Fielder\",\"placa\":\"DEL" + RUN + "\"}";
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(cria.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = extractId(cria.getBody());

        when(restTemplate.getForObject(contains("count"), eq(Map.class)))
                .thenReturn(Map.of("count", 0L));
        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/veiculos/" + id, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(33)
    @DisplayName("D4: GERENTE não pode excluir veículo (só ADMIN)")
    void gerente_naoExcluiVeiculo_403() {
        String body = "{\"tipo\":\"HATCH\",\"modelo\":\"Gol\",\"placa\":\"GER" + RUN + "\"}";
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        Long id = extractId(cria.getBody());

        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos/" + id, HttpMethod.DELETE,
                new HttpEntity<>(gerenteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(40)
    @DisplayName("E1: Transferir proprietário para novo → 200")
    void transferirProprietario_200() {
        Assumptions.assumeTrue(veiculoComProprietarioId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoComProprietarioId + "/proprietario/10",
                HttpMethod.PUT, new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(extractProprietarioId(r.getBody())).isEqualTo(10L);
    }

    @Test @Order(41)
    @DisplayName("E2: Transferir proprietário idempotente (mesmo ID) → 200 sem save")
    void transferirProprietario_idempotente_200() {
        Assumptions.assumeTrue(veiculoComProprietarioId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoComProprietarioId + "/proprietario/10",
                HttpMethod.PUT, new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(42)
    @DisplayName("E3: Remover proprietário → 204")
    void removerProprietario_204() {
        Assumptions.assumeTrue(veiculoComProprietarioId != null);
        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoComProprietarioId + "/proprietario",
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(50)
    @DisplayName("F1: GET /api/veiculos → 200 + _links")
    void listaVeiculos_hateoas() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(51)
    @DisplayName("F2: GET /api/veiculos/{id} → _links contém self")
    void veiculoDetalhe_hateoas_selfLink() {
        Assumptions.assumeTrue(veiculoId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/veiculos/" + veiculoId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        String body = r.getBody().toString();
        assertThat(body).contains("self");
    }

    @Test @Order(60)
    @DisplayName("G1: GET /api/veiculos?proprietarioId=1 → 200")
    void filtrarPorProprietario_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/veiculos?proprietarioId=1", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Long extractId(Map body) {
        if (body == null) return null;
        if (body.containsKey("id")) return ((Number) body.get("id")).longValue();
        if (body.containsKey("content") && body.get("content") instanceof Map) {
            Map content = (Map) body.get("content");
            if (content.containsKey("id")) return ((Number) content.get("id")).longValue();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private String extractPlaca(Map body) {
        if (body == null) return null;
        if (body.containsKey("placa")) return (String) body.get("placa");
        if (body.containsKey("content") && body.get("content") instanceof Map) {
            return (String) ((Map) body.get("content")).get("placa");
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Long extractProprietarioId(Map body) {
        if (body == null) return null;
        if (body.containsKey("proprietarioId") && body.get("proprietarioId") != null)
            return ((Number) body.get("proprietarioId")).longValue();
        if (body.containsKey("content") && body.get("content") instanceof Map) {
            Map content = (Map) body.get("content");
            if (content.containsKey("proprietarioId") && content.get("proprietarioId") != null)
                return ((Number) content.get("proprietarioId")).longValue();
        }
        return null;
    }
}
