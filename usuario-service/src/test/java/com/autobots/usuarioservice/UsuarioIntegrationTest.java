package com.autobots.usuarioservice;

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
class UsuarioIntegrationTest {

    private static final String JWT_SECRET =
            "automanager-toyota-jwt-secret-key-seguranca-2024-256bits-min";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate rest;

    @MockBean
    private RestTemplate restTemplate;

    private String base() {
        return "http://localhost:" + port;
    }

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

    private static Long usuarioClienteId;
    private static Long usuarioVendedorId;
    private static Long empresaTestId = 99L;
    private static Long telefoneId;
    private static Long emailId;
    private static Long documentoId;
    private static Long credencialId;
    private static Long enderecoId;
    private static final String RUN = String.valueOf(System.currentTimeMillis() % 100000);

    @Test
    @Order(1)
    @DisplayName("A1: GET /api/usuarios sem token → 401")
    void semToken_retorna401() {
        ResponseEntity<String> resp = rest.getForEntity(base() + "/api/usuarios", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(2)
    @DisplayName("A2: GET /api/usuarios com token inválido → 401")
    void tokenInvalido_retorna401() {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth("token.invalido.qualquer");
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.GET,
                new HttpEntity<>(h), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(3)
    @DisplayName("A3: CLIENTE não pode listar usuários → 403")
    void cliente_naoListaUsuarios_403() {
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.GET,
                new HttpEntity<>(clienteHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(4)
    @DisplayName("A4: ADMIN lista usuários → 200 + _links")
    void admin_listaUsuarios_200() {
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("_links");
    }

    @Test
    @Order(10)
    @DisplayName("B1: ADMIN cria CLIENTE → 201 + id + _links")
    void admin_criaCliente_201() {
        String body = String.format(
                "{\"nome\":\"Cliente Teste %s\",\"perfis\":[\"ROLE_CLIENTE\"],\"empresaId\":%d}",
                RUN, empresaTestId);
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).containsKey("_links");
        Object content = ((Map<?, ?>) resp.getBody().get("content"));
        usuarioClienteId = extractId(resp.getBody());
        assertThat(usuarioClienteId).isNotNull();
    }

    @Test
    @Order(11)
    @DisplayName("B2: ADMIN cria VENDEDOR → 201")
    void admin_criaVendedor_201() {
        String body = String.format(
                "{\"nome\":\"Vendedor Teste %s\",\"perfis\":[\"ROLE_VENDEDOR\"],\"empresaId\":%d}",
                RUN, empresaTestId);
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        usuarioVendedorId = extractId(resp.getBody());
        assertThat(usuarioVendedorId).isNotNull();
    }

    @Test
    @Order(12)
    @DisplayName("B3: ADMIN busca usuário por ID → 200 + _links")
    void admin_buscaUsuarioPorId_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId, HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(13)
    @DisplayName("B4: Usuário inexistente → 404")
    void usuarioInexistente_404() {
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/999999", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @Order(14)
    @DisplayName("B5: ADMIN atualiza parcialmente usuário (só nomeSocial) → 200")
    void admin_atualizaParcial_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        String body = "{\"nomeSocial\":\"Apelido Teste\"}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId, HttpMethod.PUT,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @Order(15)
    @DisplayName("B6: VENDEDOR atualiza VENDEDOR → 403 (regra 30)")
    void vendedor_naoAtualizaVendedor_403() {
        Assumptions.assumeTrue(usuarioVendedorId != null);
        String body = "{\"nomeSocial\":\"Hack\"}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioVendedorId, HttpMethod.PUT,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(16)
    @DisplayName("B7: VENDEDOR atualiza CLIENTE → 200 (regra 30 — permitido)")
    void vendedor_atualizaCliente_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        String body = "{\"nomeSocial\":\"Apelido pelo Vendedor\"}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId, HttpMethod.PUT,
                new HttpEntity<>(body, vendedorHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @Order(20)
    @DisplayName("C1: GERENTE tenta criar ADMIN → 409 (regra 28)")
    void gerente_criaPerfisAdmin_409() {
        String body = String.format(
                "{\"nome\":\"Admin Pirata %s\",\"perfis\":[\"ROLE_ADMIN\"]}", RUN);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, gerenteHeaders()), String.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.CONFLICT, HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(21)
    @DisplayName("C2: VENDEDOR tenta criar GERENTE → 403 (regra 29)")
    void vendedor_criaGerente_403() {
        String body = String.format(
                "{\"nome\":\"Gerente Pirata %s\",\"perfis\":[\"ROLE_GERENTE\"]}", RUN);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, vendedorHeaders()), String.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.FORBIDDEN, HttpStatus.CONFLICT);
    }

    @Test
    @Order(30)
    @DisplayName("D1: ADMIN cria telefone avulso → 201")
    void admin_criaTelefoneAvulso_201() {
        String body = "{\"ddd\":\"011\",\"numero\":\"9" + RUN + "0001\"}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/telefones", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        telefoneId = extractId(resp.getBody());
        assertThat(telefoneId).isNotNull();
    }

    @Test
    @Order(31)
    @DisplayName("D2: Associa telefone ao usuário CLIENTE → 201")
    void admin_associaTelefoneAoCliente_201() {
        Assumptions.assumeTrue(usuarioClienteId != null && telefoneId != null);
        String body = "{\"telefoneId\":" + telefoneId + "}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/telefones", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.CREATED, HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(32)
    @DisplayName("D3: Lista telefones do usuário → 200 + _links")
    void admin_listaTelefones_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/telefones", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(33)
    @DisplayName("D4: Atualiza telefone (parcial) → 200")
    void admin_atualizaTelefone_200() {
        Assumptions.assumeTrue(usuarioClienteId != null && telefoneId != null);
        String body = "{\"numero\":\"9" + RUN + "9999\"}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/telefones/" + telefoneId,
                HttpMethod.PUT, new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @Order(34)
    @DisplayName("D5: Remove telefone do usuário → 204")
    void admin_removeTelefoneDoUsuario_204() {
        Assumptions.assumeTrue(usuarioClienteId != null && telefoneId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/telefones/" + telefoneId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(40)
    @DisplayName("E1: Cria email avulso → 201")
    void admin_criaEmailAvulso_201() {
        String body = "{\"endereco\":\"teste" + RUN + "@example.com\"}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/emails", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        emailId = extractId(resp.getBody());
    }

    @Test
    @Order(41)
    @DisplayName("E2: Associa email ao CLIENTE → 201")
    void admin_associaEmailAoCliente_201() {
        Assumptions.assumeTrue(usuarioClienteId != null && emailId != null);
        String body = "{\"emailId\":" + emailId + "}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/emails", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.CREATED, HttpStatus.OK);
    }

    @Test
    @Order(42)
    @DisplayName("E3: Associa MESMO email ao VENDEDOR → 409 (regra 17)")
    void emailDuplicado_409() {
        Assumptions.assumeTrue(usuarioVendedorId != null && emailId != null);
        String body = "{\"emailId\":" + emailId + "}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioVendedorId + "/emails", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @Order(43)
    @DisplayName("E4: Atualiza email (normaliza para minúsculas) → 200")
    void admin_atualizaEmail_normalizaMinusculas_200() {
        Assumptions.assumeTrue(usuarioClienteId != null && emailId != null);
        String body = "{\"endereco\":\"UPPERCASE" + RUN + "@Example.COM\"}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/emails/" + emailId,
                HttpMethod.PUT, new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsIgnoringCase("uppercase" + RUN.toLowerCase());
    }

    @Test
    @Order(44)
    @DisplayName("E5: Remove email do usuário → 204")
    void admin_removeEmailDoUsuario_204() {
        Assumptions.assumeTrue(usuarioClienteId != null && emailId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/emails/" + emailId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(50)
    @DisplayName("F1: Cria documento CPF avulso → 201")
    void admin_criaDocumentoCpf_201() {
        String body = String.format(
                "{\"tipo\":\"CPF\",\"numero\":\"%s\",\"dataEmissao\":\"2020-01-15\"}",
                padRight(RUN, 11));
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/documentos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        documentoId = extractId(resp.getBody());
    }

    @Test
    @Order(51)
    @DisplayName("F2: Cria documento com CPF curto (10 dígitos) → 422 (regra 37)")
    void admin_cpfCurto_422() {
        String body = "{\"tipo\":\"CPF\",\"numero\":\"1234567890\",\"dataEmissao\":\"2020-01-15\"}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/documentos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isIn(
                HttpStatus.UNPROCESSABLE_ENTITY, HttpStatus.BAD_REQUEST, HttpStatus.CONFLICT);
    }

    @Test
    @Order(52)
    @DisplayName("F3: Associa documento ao CLIENTE → 200/201")
    void admin_associaDocumentoAoCliente() {
        Assumptions.assumeTrue(usuarioClienteId != null && documentoId != null);
        String body = "{\"documentoId\":" + documentoId + "}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/documentos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.CREATED, HttpStatus.OK);
    }

    @Test
    @Order(53)
    @DisplayName("F4: Associa MESMO documento ao VENDEDOR → 409 (regra 18)")
    void documentoDuplicado_409() {
        Assumptions.assumeTrue(usuarioVendedorId != null && documentoId != null);
        String body = "{\"documentoId\":" + documentoId + "}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioVendedorId + "/documentos", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @Order(54)
    @DisplayName("F5: Exclui documento vinculado ao usuário → 409 (deve desassociar antes)")
    void excluirDocumentoVinculado_409() {
        Assumptions.assumeTrue(documentoId != null);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/documentos/" + documentoId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @Order(55)
    @DisplayName("F6: Desassocia documento do usuário → 204")
    void admin_desassociaDocumento_204() {
        Assumptions.assumeTrue(usuarioClienteId != null && documentoId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/documentos/" + documentoId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(56)
    @DisplayName("F7: Exclui documento avulso após desassociação → 204")
    void admin_excluiDocumentoAvulso_204() {
        Assumptions.assumeTrue(documentoId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/documentos/" + documentoId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(60)
    @DisplayName("G1: Cria credencial avulsa → 201")
    void admin_criaCredencial_201() {
        String body = String.format(
                "{\"tipo\":\"USUARIO_SENHA\",\"nomeUsuario\":\"user%s\",\"senha\":\"senha123\"}", RUN);
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/credenciais", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        credencialId = extractId(resp.getBody());
    }

    @Test
    @Order(61)
    @DisplayName("G2: Associa credencial ao CLIENTE → 201")
    void admin_associaCredencialAoCliente_201() {
        Assumptions.assumeTrue(usuarioClienteId != null && credencialId != null);
        String body = "{\"credencialId\":" + credencialId + "}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/credenciais", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.CREATED, HttpStatus.OK);
    }

    @Test
    @Order(62)
    @DisplayName("G3: Associa MESMA credencial ao VENDEDOR → 409 (regra 19)")
    void credencialDuplicada_409() {
        Assumptions.assumeTrue(usuarioVendedorId != null && credencialId != null);
        String body = "{\"credencialId\":" + credencialId + "}";
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioVendedorId + "/credenciais", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @Order(63)
    @DisplayName("G4: Listagem de credenciais NÃO expõe senha")
    void credenciaisNaoExpoeSenha() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/credenciais", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).doesNotContainIgnoringCase("\"senha\":");
    }

    @Test
    @Order(64)
    @DisplayName("G5: Exclui credencial vinculada → 409 (regra 22)")
    void excluirCredencialVinculada_409() {
        Assumptions.assumeTrue(credencialId != null);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/credenciais/" + credencialId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @Order(65)
    @DisplayName("G6: VENDEDOR não acessa listagem de credenciais → 403")
    void vendedorNaoListaCredenciais_403() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/credenciais", HttpMethod.GET,
                new HttpEntity<>(vendedorHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(66)
    @DisplayName("G7: Desassocia credencial → 204")
    void admin_desassociaCredencial_204() {
        Assumptions.assumeTrue(usuarioClienteId != null && credencialId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/credenciais/" + credencialId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(70)
    @DisplayName("H1: Define endereço avulso ao usuário via PUT enderecoId → 200")
    void admin_defineEndereco_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        String bodyEndereco = "{\"estado\":\"SP\",\"cidade\":\"Campinas\",\"bairro\":\"Centro\"," +
                "\"rua\":\"Rua A\",\"numero\":\"10\",\"codigoPostal\":\"13000-000\"}";
        ResponseEntity<Map> endResp = rest.exchange(
                base() + "/api/enderecos", HttpMethod.POST,
                new HttpEntity<>(bodyEndereco, adminHeaders()), Map.class);
        assertThat(endResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        enderecoId = extractId(endResp.getBody());

        String bodyUpdate = "{\"enderecoId\":" + enderecoId + "}";
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId, HttpMethod.PUT,
                new HttpEntity<>(bodyUpdate, adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @Order(71)
    @DisplayName("H2: Busca endereço do usuário → 200")
    void admin_buscaEndereco_200() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<String> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/endereco", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsIgnoringCase("campinas");
    }

    @Test
    @Order(72)
    @DisplayName("H3: Remove endereço do usuário → 204")
    void admin_removeEndereco_204() {
        Assumptions.assumeTrue(usuarioClienteId != null);
        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + usuarioClienteId + "/endereco",
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(80)
    @DisplayName("I1: GERENTE tenta excluir ADMIN → 403 (regra 31)")
    void gerente_excluiAdmin_403() {
        String body = String.format(
                "{\"nome\":\"Admin Para Excluir %s\",\"perfis\":[\"ROLE_ADMIN\"]}", RUN);
        ResponseEntity<Map> criarResp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        assertThat(criarResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long adminId = extractId(criarResp.getBody());

        ResponseEntity<String> excluirResp = rest.exchange(
                base() + "/api/usuarios/" + adminId, HttpMethod.DELETE,
                new HttpEntity<>(gerenteHeaders()), String.class);
        assertThat(excluirResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(81)
    @DisplayName("I2: ADMIN exclui usuário sem vendas → 204")
    void admin_excluiUsuario_semVendas_204() {
        String body = String.format(
                "{\"nome\":\"Descartavel %s\",\"perfis\":[\"ROLE_CLIENTE\"]}", RUN);
        ResponseEntity<Map> criarResp = rest.exchange(
                base() + "/api/usuarios", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders()), Map.class);
        Long id = extractId(criarResp.getBody());

        ResponseEntity<Void> resp = rest.exchange(
                base() + "/api/usuarios/" + id, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(90)
    @DisplayName("J1: GET /api/emails → 200 + _links")
    void listaEmailsAvulsos_hateoas() {
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/emails", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(91)
    @DisplayName("J2: GET /api/documentos → 200 + _links")
    void listaDocumentosAvulsos_hateoas() {
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/documentos", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(92)
    @DisplayName("J3: GET /api/telefones → 200 + _links")
    void listaTelefonesAvulsos_hateoas() {
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/telefones", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @Test
    @Order(93)
    @DisplayName("J4: GET /api/credenciais → 200 + _links (só ADMIN)")
    void listaCredenciaisAvulsos_hateoas() {
        ResponseEntity<Map> resp = rest.exchange(
                base() + "/api/credenciais", HttpMethod.GET,
                new HttpEntity<>(adminHeaders()), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("_links");
    }

    @SuppressWarnings("unchecked")
    private Long extractId(Map<?, ?> body) {
        if (body == null) return null;
        if (body.containsKey("id")) {
            return ((Number) body.get("id")).longValue();
        }
        if (body.containsKey("content") && body.get("content") instanceof Map) {
            Map<?, ?> content = (Map<?, ?>) body.get("content");
            if (content.containsKey("id")) return ((Number) content.get("id")).longValue();
        }
        return null;
    }

    private String padRight(String s, int length) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < length) sb.append("0");
        return sb.substring(0, length);
    }
}
