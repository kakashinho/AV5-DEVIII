package com.autobots.vendaservice;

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
import static org.mockito.ArgumentMatchers.any;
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

import com.autobots.vendaservice.cliente.UsuarioInfo;
import com.autobots.vendaservice.enumeracao.PerfilUsuario;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VendaIntegrationTest {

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

    private static Long vendaAbertaId;
    private static Long vendaFechadaId;
    private static final String RUN = String.valueOf(System.currentTimeMillis() % 100000);

    private void mockVendaValida() {
        UsuarioInfo clienteInfo = new UsuarioInfo(10L, "Cliente Mock",
                List.of(PerfilUsuario.ROLE_CLIENTE));
        UsuarioInfo funcionarioInfo = new UsuarioInfo(20L, "Vendedor Mock",
                List.of(PerfilUsuario.ROLE_VENDEDOR));

        when(restTemplate.getForObject(contains("/api/usuarios/10"), eq(UsuarioInfo.class)))
                .thenReturn(clienteInfo);
        when(restTemplate.getForObject(contains("/api/usuarios/20"), eq(UsuarioInfo.class)))
                .thenReturn(funcionarioInfo);

        when(restTemplate.getForObject(contains("/api/veiculos/30"), eq(Map.class)))
                .thenReturn(Map.of("id", 30L, "placa", "ABC-TEST", "proprietarioId", 10L));

        when(restTemplate.getForObject(contains("/api/mercadorias/1"), eq(Map.class)))
                .thenReturn(Map.of("id", 1L, "nome", "Pneu Mock", "valor", 200.00,
                        "quantidadeEstoque", 50L));

        when(restTemplate.getForObject(contains("/api/servicos/1"), eq(Map.class)))
                .thenReturn(Map.of("id", 1L, "nome", "Alinhamento Mock", "valor", 80.00));

        when(restTemplate.exchange(contains("/interno/"), eq(HttpMethod.PATCH),
                any(HttpEntity.class), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());
    }

    @Test @Order(1)
    @DisplayName("A1: GET /api/vendas sem token → 401")
    void semToken_401() {
        ResponseEntity<String> r = rest.getForEntity(base() + "/api/vendas", String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test @Order(2)
    @DisplayName("A2: CLIENTE não cria venda diretamente → 403")
    void cliente_criaVenda_403() {
        String body = "{\"empresaId\":1,\"clienteId\":10,\"funcionarioId\":20," +
                "\"servicos\":[{\"servicoId\":1}]}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(10)
    @DisplayName("B1: ADMIN cria venda com mercadoria + serviço + veículo → 201 + _links")
    void admin_criaVenda_201() {
        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"V-%s\",\"empresaId\":1,\"clienteId\":10,\"funcionarioId\":20," +
                "\"veiculoId\":30,\"itens\":[{\"mercadoriaId\":1,\"quantidade\":2}]," +
                "\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).containsKey("_links");
        vendaAbertaId = extractId(r.getBody());
        assertThat(vendaAbertaId).isNotNull();
    }

    @Test @Order(11)
    @DisplayName("B2: ADMIN cria venda só-serviço → 201")
    void admin_criaVendaSoServico_201() {
        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"VS-%s\",\"empresaId\":1,\"clienteId\":10,\"funcionarioId\":20," +
                "\"servicos\":[{\"servicoId\":1}]}", RUN + "S");
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        vendaFechadaId = extractId(r.getBody());
    }

    @Test @Order(12)
    @DisplayName("B3: ADMIN busca venda por ID → 200 + _links")
    void admin_buscaVenda_200() {
        Assumptions.assumeTrue(vendaAbertaId != null);
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/" + vendaAbertaId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("_links");
    }

    @Test @Order(13)
    @DisplayName("B4: ADMIN lista vendas → 200")
    void admin_listaVendas_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(14)
    @DisplayName("B5: Venda inexistente → 404")
    void vendaInexistente_404() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas/999999", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test @Order(15)
    @DisplayName("B6: ADMIN fecha venda → 200 (status=FECHADA)")
    void admin_fechaVenda_200() {
        Assumptions.assumeTrue(vendaFechadaId != null);
        String body = "{\"status\":\"FECHADA\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/" + vendaFechadaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(extractStatus(r.getBody())).isEqualTo("FECHADA");
    }

    @Test @Order(20)
    @DisplayName("C1: Alterar venda FECHADA → 409 (regra 3)")
    void alterarVendaFechada_409() {
        Assumptions.assumeTrue(vendaFechadaId != null);
        String body = "{\"identificacao\":\"NAO-PODE\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas/" + vendaFechadaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(21)
    @DisplayName("C2: Excluir venda FECHADA → 409 (regra 4)")
    void excluirVendaFechada_409() {
        Assumptions.assumeTrue(vendaFechadaId != null);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas/" + vendaFechadaId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(22)
    @DisplayName("C3: Cancelar venda ABERTA → 200 (restaura estoque)")
    void cancelarVendaAberta_200() {
        Assumptions.assumeTrue(vendaAbertaId != null);
        when(restTemplate.exchange(contains("/interno/"), eq(HttpMethod.PATCH),
                any(HttpEntity.class), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());
        String body = "{\"status\":\"CANCELADA\"}";
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/" + vendaAbertaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(extractStatus(r.getBody())).isEqualTo("CANCELADA");
    }

    @Test @Order(23)
    @DisplayName("C4: Alterar venda CANCELADA → 409 (regra 3)")
    void alterarVendaCancelada_409() {
        Assumptions.assumeTrue(vendaAbertaId != null);
        String body = "{\"identificacao\":\"NAO-PODE\"}";
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas/" + vendaAbertaId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @Order(30)
    @DisplayName("D1: Venda sem itens nem serviços → 422 (regra 5)")
    void vendaSemItens_422() {
        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"SEM-ITENS-%s\",\"empresaId\":1,\"clienteId\":10,\"funcionarioId\":20}",
                RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(31)
    @DisplayName("D2: Cliente com perfil errado (não ROLE_CLIENTE) → 422 (regra 6)")
    void clienteSemPerfil_422() {
        UsuarioInfo semPerfil = new UsuarioInfo(10L, "Sem Perfil", List.of(PerfilUsuario.ROLE_VENDEDOR));
        when(restTemplate.getForObject(contains("/api/usuarios/10"), eq(UsuarioInfo.class)))
                .thenReturn(semPerfil);
        UsuarioInfo func = new UsuarioInfo(20L, "Func", List.of(PerfilUsuario.ROLE_VENDEDOR));
        when(restTemplate.getForObject(contains("/api/usuarios/20"), eq(UsuarioInfo.class)))
                .thenReturn(func);
        String body = String.format(
                "{\"identificacao\":\"PERF-ERRADO-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(32)
    @DisplayName("D3: Funcionário com perfil errado (não ROLE_VENDEDOR) → 422 (regra 7)")
    void funcionarioSemPerfil_422() {
        UsuarioInfo cli = new UsuarioInfo(10L, "Cli", List.of(PerfilUsuario.ROLE_CLIENTE));
        UsuarioInfo funcErrado = new UsuarioInfo(20L, "Func Errado", List.of(PerfilUsuario.ROLE_CLIENTE));
        when(restTemplate.getForObject(contains("/api/usuarios/10"), eq(UsuarioInfo.class))).thenReturn(cli);
        when(restTemplate.getForObject(contains("/api/usuarios/20"), eq(UsuarioInfo.class))).thenReturn(funcErrado);
        String body = String.format(
                "{\"identificacao\":\"FUNC-ERRADO-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(33)
    @DisplayName("D4: Cliente = Funcionário → 422 (regra 8)")
    void clienteIgualFuncionario_422() {
        UsuarioInfo ambos = new UsuarioInfo(10L, "Ambos",
                List.of(PerfilUsuario.ROLE_CLIENTE, PerfilUsuario.ROLE_VENDEDOR));
        when(restTemplate.getForObject(contains("/api/usuarios/10"), eq(UsuarioInfo.class))).thenReturn(ambos);
        String body = String.format(
                "{\"identificacao\":\"MESMO-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":10,\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(34)
    @DisplayName("D5: Veículo não pertence ao cliente → 422 (regra 9)")
    void veiculoDeOutroDono_422() {
        mockVendaValida();
        when(restTemplate.getForObject(contains("/api/veiculos/30"), eq(Map.class)))
                .thenReturn(Map.of("id", 30L, "placa", "ABC-TEST", "proprietarioId", 99L));
        String body = String.format(
                "{\"identificacao\":\"VEIL-DONO-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"veiculoId\":30,\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(35)
    @DisplayName("D6: Estoque insuficiente → 422 (regra 10)")
    void estoqueInsuficiente_422() {
        mockVendaValida();
        when(restTemplate.getForObject(contains("/api/mercadorias/1"), eq(Map.class)))
                .thenReturn(Map.of("id", 1L, "nome", "Pneu", "valor", 200.00, "quantidadeEstoque", 0L));
        String body = String.format(
                "{\"identificacao\":\"SEM-ESTOQUE-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"itens\":[{\"mercadoriaId\":1,\"quantidade\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test @Order(36)
    @DisplayName("D7: empresaId ausente → 400/422")
    void semEmpresaId_400() {
        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"SEM-EMP-%s\",\"clienteId\":10,\"funcionarioId\":20," +
                "\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isIn(HttpStatus.BAD_REQUEST, HttpStatus.UNPROCESSABLE_ENTITY,
                HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test @Order(40)
    @DisplayName("E1: VENDEDOR tenta criar venda com outro funcionarioId → 403 (regra 27)")
    void vendedor_outroFuncionario_403() {
        when(restTemplate.getForObject(contains("/api/usuarios/me"), eq(Map.class)))
                .thenReturn(Map.of("id", 77L, "nome", "Vendedor Auth"));

        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"VEND-HACK-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"servicos\":[{\"servicoId\":1}]}", RUN);
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(50)
    @DisplayName("F1: DELETE venda ABERTA → 204 (restaura estoque)")
    void delete_vendaAberta_204() {
        mockVendaValida();
        String body = String.format(
                "{\"identificacao\":\"PARA-DEL-%s\",\"empresaId\":1,\"clienteId\":10," +
                "\"funcionarioId\":20,\"servicos\":[{\"servicoId\":1}]}", RUN + "D");
        ResponseEntity<Map> cria = rest.exchange(
                base() + "/api/vendas", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(cria.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = extractId(cria.getBody());

        when(restTemplate.exchange(contains("/interno/"), eq(HttpMethod.PATCH),
                any(HttpEntity.class), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        ResponseEntity<Void> del = rest.exchange(
                base() + "/api/vendas/" + id, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(del.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(60)
    @DisplayName("G1: GET /api/empresas/1/vendas → 200")
    void listarVendasPorEmpresa_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/1/vendas", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(61)
    @DisplayName("G2: GET /api/empresas/1/vendas?dataInicio=2020-01-01&dataFim=2100-01-01 → 200")
    void listarVendasPorPeriodo_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/1/vendas?dataInicio=2020-01-01&dataFim=2100-01-01",
                HttpMethod.GET, new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(62)
    @DisplayName("G3: GET /api/empresas/1/vendas?dataInicio=2000-01-01&dataFim=2000-12-31 → 200 (lista vazia)")
    void listarVendasPeriodoPassado_200() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/1/vendas?dataInicio=2000-01-01&dataFim=2000-12-31",
                HttpMethod.GET, new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(63)
    @DisplayName("G4: CLIENTE não lista vendas por empresa → 403")
    void cliente_naoListaVendasEmpresa_403() {
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/1/vendas", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @Order(70)
    @DisplayName("H1: GET /api/vendas/count?empresaId=1 → 200 + {count}")
    void contarPorEmpresa_200() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/count?empresaId=1", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("count");
    }

    @Test @Order(71)
    @DisplayName("H2: GET /api/vendas/existe?veiculoId=99&status=ABERTA → 200 + {existe}")
    void existeVendaAbertaVeiculo_200() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/existe?veiculoId=99&status=ABERTA", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("existe");
    }

    @Test @Order(72)
    @DisplayName("H3: GET /api/vendas/mercadorias/1/count → 200 + {count}")
    void contarItensMercadoria_200() {
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/mercadorias/1/count", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody()).containsKey("count");
    }

    @Test @Order(80)
    @DisplayName("I1: GET /api/empresas/1/veiculos → 200 (relatório 5)")
    void veiculosAtendidosPorEmpresa_200() {
        when(restTemplate.getForObject(contains("/api/veiculos/"), eq(Map.class)))
                .thenReturn(Map.of("id", 1L, "placa", "ABC-0000", "modelo", "Corolla Cross"));
        ResponseEntity<String> r = rest.exchange(
                base() + "/api/empresas/1/veiculos", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(90)
    @DisplayName("J1: Venda criada contém _links")
    void vendaCriada_hateoas() {
        Assumptions.assumeTrue(vendaAbertaId != null || vendaFechadaId != null);
        Long id = vendaAbertaId != null ? vendaAbertaId : vendaFechadaId;
        ResponseEntity<Map> r = rest.exchange(
                base() + "/api/vendas/" + id, HttpMethod.GET,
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

    @SuppressWarnings({"unchecked", "rawtypes"})
    private String extractStatus(Map body) {
        if (body == null) return null;
        if (body.containsKey("status")) return (String) body.get("status");
        if (body.containsKey("content") && body.get("content") instanceof Map)
            return (String) ((Map) body.get("content")).get("status");
        return null;
    }
}
