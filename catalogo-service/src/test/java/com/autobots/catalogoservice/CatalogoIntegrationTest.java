package com.autobots.catalogoservice;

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
class CatalogoIntegrationTest {

    private static final String JWT_SECRET =
            "automanager-toyota-jwt-secret-key-seguranca-2024-256bits-min";
    private static final String INTERNAL_TOKEN =
            "automanager-internal-svc-2024-troque-em-producao";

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

    private static Long mercadoriaId;
    private static Long mercadoriaComEmpresaId;
    private static Long servicoId;
    private static final String RUN = String.valueOf(System.currentTimeMillis() % 100000);

    @Test @Order(1)
    @DisplayName("A1: GET /api/mercadorias sem token → 401")
    void semToken_401() {
        ResponseEntity<String> r = rest.getForEntity(base() + "/api/mercadorias", String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test @Order(2)
    @DisplayName("A2: CLIENTE não acessa /api/mercadorias → 403")
    void cliente_mercadorias_403() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(3)
    @DisplayName("A3: VENDEDOR lê catálogo → 200")
    void vendedor_leMercadorias_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.GET,
                new HttpEntity<>(vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(10)
    @DisplayName("B1: ADMIN cria mercadoria → 201 + _links")
    void admin_criaMercadoria_201() {
        String body = String.format(
                "{\"nome\":\"Pneu %s\",\"descricao\":\"Pneu de teste\",\"valor\":450.00," +
                "\"quantidadeEstoque\":10,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).containsKey("_links");
        mercadoriaId = extractId(r.getBody());
        assertThat(mercadoriaId).isNotNull();
    }

    @Test @Order(11)
    @DisplayName("B2: ADMIN busca mercadoria por ID → 200 + _links")
    void admin_buscaMercadoria_200() {
        Assumptions.assumeTrue(mercadoriaId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(12)
    @DisplayName("B3: GERENTE não pode criar (sem estar na lista de permissão) → acessa só ADMIN/GERENTE")
    void gerente_criaMercadoria_201() {
        String body = String.format(
                "{\"nome\":\"Roda Gerente %s\",\"descricao\":\"x\",\"valor\":100.00," +
                "\"quantidadeEstoque\":5,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, gerenteHeaders()), String.class);
        assertThat(r.getStatusCode()).isIn(HttpStatus.CREATED, HttpStatus.OK);
    }

    @Test @Order(13)
    @DisplayName("B4: VENDEDOR não pode criar mercadoria → 403")
    void vendedor_criaMercadoria_403() {
        String body = String.format(
                "{\"nome\":\"Roda Vendedor %s\",\"descricao\":\"x\",\"valor\":100.00," +
                "\"quantidadeEstoque\":5,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(14)
    @DisplayName("B5: Mercadoria inexistente → 404")
    void mercadoriaInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias/999999", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(15)
    @DisplayName("B6: PUT mercadoria (atualização parcial só valor) → 200")
    void admin_atualizaMercadoria_200() {
        Assumptions.assumeTrue(mercadoriaId != null);
        String body = "{\"valor\":480.00}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(20)
    @DisplayName("C1: PATCH CONSUMIR 3 unidades → 200 (estoque = 7)")
    void patch_consumir_200() {
        Assumptions.assumeTrue(mercadoriaId != null);
        String body = "{\"quantidade\":3,\"operacao\":\"CONSUMIR\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId + "/estoque", HttpMethod.PATCH,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(extractEstoque(r.getBody())).isEqualTo(7);
    }

    @Test @Order(21)
    @DisplayName("C2: PATCH RESTAURAR 2 unidades → 200 (estoque = 9)")
    void patch_restaurar_200() {
        Assumptions.assumeTrue(mercadoriaId != null);
        String body = "{\"quantidade\":2,\"operacao\":\"RESTAURAR\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId + "/estoque", HttpMethod.PATCH,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(extractEstoque(r.getBody())).isEqualTo(9);
    }

    @Test @Order(22)
    @DisplayName("C3: PATCH CONSUMIR mais que disponível → 409 (regra 11)")
    void patch_consumirMaisQueEstoque_409() {
        Assumptions.assumeTrue(mercadoriaId != null);
        String body = "{\"quantidade\":9999,\"operacao\":\"CONSUMIR\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId + "/estoque", HttpMethod.PATCH,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(23)
    @DisplayName("C4: Criar mercadoria com estoque negativo → 400 (regra 12)")
    void criar_estoqueNegativo_400() {
        String body = String.format(
                "{\"nome\":\"Invalida %s\",\"descricao\":\"x\",\"valor\":10.00," +
                "\"quantidadeEstoque\":-1,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isIn(HttpStatus.BAD_REQUEST, HttpStatus.UNPROCESSABLE_ENTITY,
                HttpStatus.CONFLICT);
    }

    @Test @Order(24)
    @DisplayName("C5: Rota interna CONSUMIR com X-Internal-Token correto → 200")
    void rota_interna_tokenCorreto_200() {
        Assumptions.assumeTrue(mercadoriaId != null);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("X-Internal-Token", INTERNAL_TOKEN);
        String body = "{\"quantidade\":1,\"operacao\":\"CONSUMIR\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/interno/" + mercadoriaId + "/estoque", HttpMethod.PATCH,
                new HttpEntity<>(body, h), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(25)
    @DisplayName("C6: Rota interna com X-Internal-Token errado → 403")
    void rota_interna_tokenErrado_403() {
        Assumptions.assumeTrue(mercadoriaId != null);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("X-Internal-Token", "token-errado");
        String body = "{\"quantidade\":1,\"operacao\":\"CONSUMIR\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias/interno/" + mercadoriaId + "/estoque", HttpMethod.PATCH,
                new HttpEntity<>(body, h), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(30)
    @DisplayName("D1: Associa mercadoria à empresa 1 via PATCH → 200")
    void patch_associaMercadoria_empresa_200() {
        String body = String.format(
                "{\"nome\":\"Roda Empresa %s\",\"descricao\":\"x\",\"valor\":300.00," +
                "\"quantidadeEstoque\":5,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(cria.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        mercadoriaComEmpresaId = extractId(cria.getBody());

        String patch = "{\"empresaId\":1}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaComEmpresaId + "/empresa", HttpMethod.PATCH,
                new HttpEntity<>(patch, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(31)
    @DisplayName("D2: DELETE mercadoria associada a empresa → 409 (regra 13)")
    void delete_mercadoriaComEmpresa_409() {
        Assumptions.assumeTrue(mercadoriaComEmpresaId != null);
        when(restTemplate.getForObject(contains("existe"), eq(Map.class)))
                .thenReturn(Map.of("existe", false));
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaComEmpresaId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(32)
    @DisplayName("D3: DELETE mercadoria sem empresa, com vendas vinculadas → 409 (regra 14)")
    void delete_mercadoriaComVendas_409() {
        Assumptions.assumeTrue(mercadoriaId != null);
        when(restTemplate.getForObject(contains("existe"), eq(Map.class)))
                .thenReturn(Map.of("existe", true));
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/mercadorias/" + mercadoriaId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(33)
    @DisplayName("D4: DELETE mercadoria sem empresa e sem vendas → 204")
    void delete_mercadoriaSemRestricoes_204() {
        String body = String.format(
                "{\"nome\":\"Descartavel %s\",\"descricao\":\"x\",\"valor\":10.00," +
                "\"quantidadeEstoque\":0,\"validade\":\"2030-01-01\",\"fabricacao\":\"2026-01-01\"}", RUN);
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        Long id = extractId(cria.getBody());

        when(restTemplate.getForObject(contains("existe"), eq(Map.class)))
                .thenReturn(Map.of("existe", false));

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/mercadorias/" + id, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(40)
    @DisplayName("E1: ADMIN cria serviço → 201 + _links")
    void admin_criaServico_201() {
        String body = String.format(
                "{\"nome\":\"Alinhamento %s\",\"descricao\":\"Serviço de alinhamento\",\"valor\":80.00}", RUN);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/servicos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).containsKey("_links");
        servicoId = extractId(r.getBody());
        assertThat(servicoId).isNotNull();
    }

    @Test @Order(41)
    @DisplayName("E2: ADMIN busca serviço por ID → 200 + _links")
    void admin_buscaServico_200() {
        Assumptions.assumeTrue(servicoId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/servicos/" + servicoId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(42)
    @DisplayName("E3: PUT serviço (atualização parcial só valor) → 200")
    void admin_atualizaServico_200() {
        Assumptions.assumeTrue(servicoId != null);
        String body = "{\"valor\":90.00}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/servicos/" + servicoId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(43)
    @DisplayName("E4: VENDEDOR não pode criar serviço → 403")
    void vendedor_criaServico_403() {
        String body = String.format(
                "{\"nome\":\"Serv Vendedor %s\",\"valor\":50.00}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/servicos", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(44)
    @DisplayName("E5: CLIENTE não acessa /api/servicos → 403")
    void cliente_servicos_403() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/servicos", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(45)
    @DisplayName("E6: DELETE serviço descartável → 204")
    void admin_deleteServico_204() {
        String body = String.format(
                "{\"nome\":\"Serv Desc %s\",\"valor\":10.00}", RUN + "X");
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/servicos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        Long id = extractId(cria.getBody());

        when(restTemplate.getForObject(contains("interno"), eq(Map.class)))
                .thenReturn(Map.of("count", 0L));

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/servicos/" + id, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(50)
    @DisplayName("F1: GET /api/mercadorias → 200 + _links")
    void listaMercadorias_hateoas() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/mercadorias", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(51)
    @DisplayName("F2: GET /api/servicos → 200 + _links")
    void listaServicos_hateoas() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/servicos", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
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
    private int extractEstoque(Map body) {
        if (body == null) return -1;
        if (body.containsKey("quantidadeEstoque"))
            return ((Number) body.get("quantidadeEstoque")).intValue();
        if (body.containsKey("content") && body.get("content") instanceof Map) {
            Map content = (Map) body.get("content");
            if (content.containsKey("quantidadeEstoque"))
                return ((Number) content.get("quantidadeEstoque")).intValue();
        }
        return -1;
    }
}
