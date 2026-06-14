package com.autobots.gatewayservice.filtro;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.Enumeration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class GatewayFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(GatewayFilter.class);

    private final RestTemplate restTemplate = new RestTemplate(new HttpComponentsClientHttpRequestFactory());

    @Value("${gateway.auth.url}")
    private String authUrl;

    @Value("${gateway.usuario.url}")
    private String usuarioUrl;

    @Value("${gateway.empresa.url}")
    private String empresaUrl;

    @Value("${gateway.catalogo.url}")
    private String catalogoUrl;

    @Value("${gateway.veiculo.url}")
    private String veiculoUrl;

    @Value("${gateway.venda.url}")
    private String vendaUrl;

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("/".equals(path) && "GET".equalsIgnoreCase(method)) {
            chain.doFilter(servletRequest, servletResponse);
            return;
        }

        String targetBase = resolverServico(path);
        if (targetBase == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.setContentType("application/json");
            response.getWriter().write("{\"erro\": \"Rota não encontrada\"}");
            return;
        }

        boolean rotaPublica = path.startsWith("/auth/");

        if (!rotaPublica) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"erro\": \"Token ausente\"}");
                return;
            }

            try {
                HttpHeaders validHeaders = new HttpHeaders();
                validHeaders.set("Authorization", authHeader);
                restTemplate.exchange(authUrl + "/auth/validar",
                        HttpMethod.GET, new HttpEntity<>(validHeaders), Map.class);
            } catch (HttpClientErrorException e) {
                response.setStatus(e.getStatusCode().value());
                response.setContentType("application/json");
                response.getWriter().write("{\"erro\": \"Token inválido ou expirado\"}");
                return;
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                response.setContentType("application/json");
                response.getWriter().write("{\"erro\": \"Auth-service indisponível\"}");
                return;
            }
        }

        try {
            String targetUrl = targetBase + path;
            String queryString = request.getQueryString();
            if (queryString != null) {
                targetUrl += "?" + queryString;
            }

            HttpHeaders headers = new HttpHeaders();
            Enumeration<String> headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                String lower = headerName.toLowerCase();
                if (lower.equals("content-length") || lower.equals("host")
                        || lower.equals("transfer-encoding") || lower.equals("connection")
                        || lower.equals("accept-encoding")) {
                    continue;
                }
                headers.set(headerName, request.getHeader(headerName));
            }

            String fwdHost = request.getHeader("Host");
            if (fwdHost == null || fwdHost.isBlank()) {
                fwdHost = request.getServerName() + ":" + request.getServerPort();
            }
            headers.set("X-Forwarded-Host", fwdHost);
            headers.set("X-Forwarded-Proto", request.getScheme());
            headers.set("X-Forwarded-Port", String.valueOf(request.getServerPort()));

            byte[] body = request.getInputStream().readAllBytes();
            HttpEntity<byte[]> entity = body.length > 0 ? new HttpEntity<>(body, headers) : new HttpEntity<>(headers);

            ResponseEntity<byte[]> targetResponse = restTemplate.exchange(
                    URI.create(targetUrl),
                    HttpMethod.valueOf(method),
                    entity,
                    byte[].class);

            response.setStatus(targetResponse.getStatusCode().value());
            if (targetResponse.getHeaders().getContentType() != null) {
                response.setContentType(targetResponse.getHeaders().getContentType().toString());
            }

            byte[] responseBody = targetResponse.getBody();
            if (responseBody != null && responseBody.length > 0) {
                OutputStream out = response.getOutputStream();
                out.write(responseBody);
                out.flush();
            }

        } catch (HttpClientErrorException e) {
            response.setStatus(e.getStatusCode().value());
            response.setContentType("application/json");
            byte[] errBody = e.getResponseBodyAsByteArray();
            if (errBody.length > 0) {
                response.getOutputStream().write(errBody);
            }
        } catch (Exception e) {
            log.error("Erro ao rotear para {}: {}", path, e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            response.setContentType("application/json");
            response.getWriter().write("{\"erro\": \"Serviço indisponível\"}");
        }
    }

    private String resolverServico(String path) {
        if (path.startsWith("/auth/") || path.equals("/auth")) return authUrl;

        if (path.matches("/api/empresas/\\d+/usuarios.*")) return empresaUrl;
        if (path.matches("/api/empresas/\\d+/mercadorias.*")) return catalogoUrl;
        if (path.matches("/api/empresas/\\d+/servicos.*")) return catalogoUrl;
        if (path.matches("/api/empresas/\\d+/vendas.*")) return vendaUrl;
        if (path.matches("/api/empresas/\\d+/veiculos.*")) return vendaUrl;

        if (path.matches("/api/usuarios/\\d+/.*")) return usuarioUrl;

        if (path.startsWith("/api/documentos")  || path.startsWith("/api/emails")
         || path.startsWith("/api/telefones")   || path.startsWith("/api/enderecos")
         || path.startsWith("/api/credenciais")) return usuarioUrl;

        if (path.startsWith("/api/usuarios") || path.startsWith("/usuarios")) return usuarioUrl;
        if (path.startsWith("/api/empresas") || path.startsWith("/empresas")) return empresaUrl;
        if (path.startsWith("/api/mercadorias") || path.startsWith("/api/servicos")) return catalogoUrl;
        if (path.startsWith("/api/veiculos") || path.startsWith("/veiculos")) return veiculoUrl;
        if (path.startsWith("/api/vendas") || path.startsWith("/vendas")) return vendaUrl;

        return null;
    }
}
