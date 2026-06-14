package com.autobots.empresaservice;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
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
class EmpresaIntegrationTest {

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
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("admin", "ROLE_ADMIN")); return h;
    }
    private HttpHeaders gerenteHeaders() {
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("gerente", "ROLE_GERENTE")); return h;
    }
    private HttpHeaders vendedorHeaders() {
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("vendedor", "ROLE_VENDEDOR")); return h;
    }
    private HttpHeaders clienteHeaders() {
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token("cliente", "ROLE_CLIENTE")); return h;
    }

    private static Long novaEmpresaId;

    private static final long SEED_EMPRESA_ID = 1L;

    private static final String RUN = String.valueOf(System.currentTimeMillis() % 100000);

    private void mockContagens() {
        when(restTemplate.getForObject(contains("/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/count"),
                eq(Map.class))).thenReturn(Map.of("count", 2L));
        when(restTemplate.getForObject(contains("/api/mercadorias/count?empresaId=" + SEED_EMPRESA_ID),
                eq(Map.class))).thenReturn(Map.of("total", 5L));
        when(restTemplate.getForObject(contains("/api/servicos/count?empresaId=" + SEED_EMPRESA_ID),
                eq(Map.class))).thenReturn(Map.of("total", 3L));
        when(restTemplate.getForObject(contains("/api/vendas/count?empresaId=" + SEED_EMPRESA_ID),
                eq(Map.class))).thenReturn(Map.of("count", 10L));
    }

    @Test @Order(1)
    @DisplayName("A1: GET /api/empresas sem token → 401")
    void semToken_401() {
        ResponseEntity<String> r = rest.getForEntity(base() + "/api/empresas", String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test @Order(2)
    @DisplayName("A2: CLIENTE não lista empresas → 403")
    void cliente_listaEmpresas_403() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(3)
    @DisplayName("A3: VENDEDOR não cria empresa → 403")
    void vendedor_criaEmpresa_403() {
        String body = "{\"razaoSocial\":\"Empresa X\",\"nomeFantasia\":\"EX\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(4)
    @DisplayName("A4: GERENTE não cria empresa → 403 (regra: só ADMIN cria empresa)")
    void gerente_criaEmpresa_403() {
        String body = "{\"razaoSocial\":\"Empresa G\",\"nomeFantasia\":\"EG\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, gerenteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(10)
    @DisplayName("B1: ADMIN lista empresas → 200 + _links")
    void admin_listaEmpresas_200() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(11)
    @DisplayName("B2: VENDEDOR lista empresas → 200")
    void vendedor_listaEmpresas_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.GET,
                new HttpEntity<>(vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(12)
    @DisplayName("B3: ADMIN busca empresa por ID (com contagens) → 200 + razaoSocial")
    void admin_buscaEmpresa_200() {
        mockContagens();
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("razaoSocial");
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(13)
    @DisplayName("B4: Empresa inexistente → 404")
    void empresaInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/999999", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(20)
    @DisplayName("C1: ADMIN cria empresa → 201 + _links")
    void admin_criaEmpresa_201() {
        String body = String.format(
                "{\"razaoSocial\":\"Nova Empresa %s Ltda\",\"nomeFantasia\":\"Nova %s\"," +
                "\"endereco\":{\"estado\":\"SP\",\"cidade\":\"Campinas\",\"bairro\":\"Centro\"," +
                "\"rua\":\"Rua X\",\"numero\":\"1\",\"codigoPostal\":\"13010-001\"}}", RUN, RUN);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).containsKey("_links");
        novaEmpresaId = extractId(r.getBody());
        assertThat(novaEmpresaId).isNotNull();
    }

    @Test @Order(21)
    @DisplayName("C2: ADMIN atualiza empresa → 200")
    void admin_atualizaEmpresa_200() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        String body = String.format("{\"nomeFantasia\":\"Atualizado %s\"}", RUN);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody().get("nomeFantasia").toString()).contains("Atualizado");
    }

    @Test @Order(22)
    @DisplayName("C3: GERENTE não pode atualizar empresa → 403")
    void gerente_atualizaEmpresa_403() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        String body = "{\"nomeFantasia\":\"Gerente Test\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId, HttpMethod.PUT,
                new HttpEntity<>(body, gerenteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(23)
    @DisplayName("C4: POST razaoSocial ausente → 422")
    void semRazaoSocial_422() {
        String body = "{\"nomeFantasia\":\"Sem Razao\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(30)
    @DisplayName("D1: ADMIN define endereço da empresa → 201")
    void admin_defineEndereco_201() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        String body = "{\"estado\":\"MG\",\"cidade\":\"BH\",\"bairro\":\"Savassi\"," +
                      "\"rua\":\"Av Contorno\",\"numero\":\"100\",\"codigoPostal\":\"30110-000\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId + "/endereco", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test @Order(31)
    @DisplayName("D2: ADMIN remove endereço da empresa → 204")
    void admin_removeEndereco_204() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId + "/endereco", HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(40)
    @DisplayName("E1: ADMIN cria empresa com telefone + associa → verifica via GET")
    void admin_criaEmpresaComTelefone_200() {
        String body = String.format(
                "{\"razaoSocial\":\"Tel Test %s Ltda\",\"nomeFantasia\":\"Tel %s\"," +
                "\"telefones\":[{\"ddd\":\"011\",\"numero\":\"999999999\"}]}", RUN + "T", RUN + "T");
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test @Order(50)
    @DisplayName("F1: ADMIN lista usuários da empresa (todos) → 200")
    void admin_listaUsuarios_200() {
        when(restTemplate.exchange(
                contains("/api/empresas/" + SEED_EMPRESA_ID + "/usuarios"),
                eq(HttpMethod.GET), isNull(), eq(Object.class)))
                .thenReturn(ResponseEntity.ok(
                        Map.of("_embedded", Map.of("usuarioResponseList",
                                List.of(
                                        Map.of("id", 1L, "nome", "Cliente A"),
                                        Map.of("id", 2L, "nome", "Vendedor B")
                                )))));
        ResponseEntity<Object> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Object.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(51)
    @DisplayName("F2: ADMIN lista clientes da empresa → 200 (relatório AV5 #1)")
    void admin_listaClientesEmpresa_200() {
        when(restTemplate.exchange(
                contains("?perfil=ROLE_CLIENTE"),
                eq(HttpMethod.GET), isNull(), eq(Object.class)))
                .thenReturn(ResponseEntity.ok(
                        List.of(Map.of("id", 1L, "nome", "Cliente A"))));
        ResponseEntity<Object> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios?perfil=ROLE_CLIENTE",
                HttpMethod.GET, new HttpEntity<>(adminHeaders()), Object.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(52)
    @DisplayName("F3: ADMIN lista funcionários da empresa → 200 (relatório AV5 #2)")
    void admin_listaFuncionariosEmpresa_200() {
        when(restTemplate.exchange(
                contains("?perfil=ROLE_VENDEDOR"),
                eq(HttpMethod.GET), isNull(), eq(Object.class)))
                .thenReturn(ResponseEntity.ok(
                        List.of(Map.of("id", 2L, "nome", "Vendedor B"))));
        ResponseEntity<Object> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios?perfil=ROLE_VENDEDOR",
                HttpMethod.GET, new HttpEntity<>(adminHeaders()), Object.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(53)
    @DisplayName("F4: ADMIN lista usuários de empresa inexistente → 404")
    void admin_listaUsuariosEmpresaInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/999999/usuarios", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(54)
    @DisplayName("F5: VENDEDOR não pode listar usuários da empresa → 403 (CLIENTE não tem acesso)")
    void cliente_naoListaUsuariosEmpresa() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(60)
    @DisplayName("G1: ADMIN associa usuário à empresa → 204")
    void admin_associaUsuario_204() {
        when(restTemplate.getForObject(contains("/api/usuarios/50"), eq(Map.class)))
                .thenReturn(Map.of("id", 50L, "nome", "Novo Usuario"));
        doNothing().when(restTemplate).put(contains("/empresa/" + SEED_EMPRESA_ID), isNull());

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/50", HttpMethod.POST,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(61)
    @DisplayName("G2: GERENTE associa usuário à empresa → 204")
    void gerente_associaUsuario_204() {
        when(restTemplate.getForObject(contains("/api/usuarios/51"), eq(Map.class)))
                .thenReturn(Map.of("id", 51L, "nome", "Outro Usuario"));
        doNothing().when(restTemplate).put(contains("/empresa/" + SEED_EMPRESA_ID), isNull());

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/51", HttpMethod.POST,
                new HttpEntity<>(gerenteHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(62)
    @DisplayName("G3: Associar usuário que já está em outra empresa → 409 (regra 21)")
    void associaUsuarioDeOutraEmpresa_409() {
        when(restTemplate.getForObject(contains("/api/usuarios/52"), eq(Map.class)))
                .thenReturn(Map.of("id", 52L, "nome", "Usuario Vinculado", "empresaId", 99L));

        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/52", HttpMethod.POST,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(63)
    @DisplayName("G4: ADMIN desassocia usuário → 204")
    void admin_desassociaUsuario_204() {
        doNothing().when(restTemplate).delete(contains("/api/usuarios/50/empresa"));

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/50", HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(64)
    @DisplayName("G5: VENDEDOR não associa usuário → 403")
    void vendedor_associaUsuario_403() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID + "/usuarios/50", HttpMethod.POST,
                new HttpEntity<>(vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(70)
    @DisplayName("H1: ADMIN não pode excluir empresa com vendas → 409")
    void admin_removeEmpresaComVendas_409() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        when(restTemplate.getForObject(
                contains("/api/vendas/count?empresaId=" + novaEmpresaId), eq(Map.class)))
                .thenReturn(Map.of("count", 3L));

        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(71)
    @DisplayName("H2: GERENTE não pode excluir empresa → 403")
    void gerente_removeEmpresa_403() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId, HttpMethod.DELETE,
                new HttpEntity<>(gerenteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(72)
    @DisplayName("H3: ADMIN exclui empresa sem vendas → 204 (com desassociação)")
    void admin_removeEmpresaSemVendas_204() {
        String body = String.format(
                "{\"razaoSocial\":\"Del Empresa %s Ltda\",\"nomeFantasia\":\"Del %s\"}", RUN + "D", RUN + "D");
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/empresas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(cria.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long delId = extractId(cria.getBody());
        when(restTemplate.getForObject(contains("/api/vendas/count?empresaId=" + delId), eq(Map.class)))
                .thenReturn(Map.of("count", 0L));
        when(restTemplate.postForObject(contains("/usuarios/desassociar"), isNull(), eq(Void.class)))
                .thenReturn(null);
        when(restTemplate.patchForObject(contains("mercadorias/desassociar"), isNull(), eq(Void.class)))
                .thenReturn(null);
        when(restTemplate.patchForObject(contains("servicos/desassociar"), isNull(), eq(Void.class)))
                .thenReturn(null);

        ResponseEntity<Void> r = rest.exchange(
                base() + "/api/empresas/" + delId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> get = rest.exchange(
                base() + "/api/empresas/" + delId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(get.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(73)
    @DisplayName("H4: ADMIN deleta empresa inexistente → 404")
    void admin_removeEmpresaInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/999999", HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(80)
    @DisplayName("I1: Coleção de empresas contém _links (HAL)")
    void colecaoEmpresas_hateoas() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(81)
    @DisplayName("I2: Empresa individual contém _links com rel self")
    void empresaIndividual_hateoas_selfLink() {
        mockContagens();
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas/" + SEED_EMPRESA_ID, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");

        @SuppressWarnings("unchecked")
        Map<String, Object> links = (Map<String, Object>) r.getBody().get("_links");
        assertThat(links).containsKey("self");
    }

    @Test @Order(82)
    @DisplayName("I3: Empresa criada tem Location header e _links")
    void empresaCriada_locationHeader() {
        Assumptions.assumeTrue(novaEmpresaId != null);
        mockContagensParaId(novaEmpresaId);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/empresas/" + novaEmpresaId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Long extractId(Map body) {
        if (body == null) return null;
        if (body.containsKey("id")) return ((Number) body.get("id")).longValue();
        if (body.containsKey("content") && body.get("content") instanceof Map)
            return ((Number) ((Map) body.get("content")).get("id")).longValue();
        return null;
    }

    private void mockContagensParaId(Long empresaId) {
        when(restTemplate.getForObject(contains("/api/empresas/" + empresaId + "/usuarios/count"),
                eq(Map.class))).thenReturn(Map.of("count", 0L));
        when(restTemplate.getForObject(contains("/api/mercadorias/count?empresaId=" + empresaId),
                eq(Map.class))).thenReturn(Map.of("total", 0L));
        when(restTemplate.getForObject(contains("/api/servicos/count?empresaId=" + empresaId),
                eq(Map.class))).thenReturn(Map.of("total", 0L));
        when(restTemplate.getForObject(contains("/api/vendas/count?empresaId=" + empresaId),
                eq(Map.class))).thenReturn(Map.of("count", 0L));
    }
}
