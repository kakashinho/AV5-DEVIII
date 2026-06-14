package com.autobots.vendaservice.cliente;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate rt = new RestTemplate(new HttpComponentsClientHttpRequestFactory());
        rt.setInterceptors(List.of(new TokenInterceptor()));
        return rt;
    }
}
