package com.autobots.vendaservice.cliente;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

public class TokenInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                         ClientHttpRequestExecution execution) throws IOException {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest servletRequest = attrs.getRequest();
            String auth = servletRequest.getHeader("Authorization");
            if (auth != null) {
                request.getHeaders().set("Authorization", auth);
            }

            request.getHeaders().set("X-Forwarded-Proto", servletRequest.getScheme());
            request.getHeaders().set("X-Forwarded-Host",
                    servletRequest.getServerName() + ":" + servletRequest.getServerPort());
            request.getHeaders().set("X-Forwarded-Port", String.valueOf(servletRequest.getServerPort()));
        }
        return execution.execute(request, body);
    }
}
