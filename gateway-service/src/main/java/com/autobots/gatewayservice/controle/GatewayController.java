package com.autobots.gatewayservice.controle;

import java.util.List;

import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class GatewayController {

    @GetMapping("/")
    public ResponseEntity<RepresentationModel<?>> apiMap() {
        String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        RepresentationModel<?> model = RepresentationModel.of(null,
                List.of(
                        Link.of(base + "/auth/login").withRel("login"),
                        Link.of(base + "/auth/login/codigo-barra").withRel("login-codigo-barra"),
                        Link.of(base + "/auth/validar").withRel("validar-token"),
                        Link.of(base + "/api/usuarios").withRel("usuarios"),
                        Link.of(base + "/api/empresas").withRel("empresas"),
                        Link.of(base + "/api/mercadorias").withRel("mercadorias"),
                        Link.of(base + "/api/servicos").withRel("servicos"),
                        Link.of(base + "/api/veiculos").withRel("veiculos"),
                        Link.of(base + "/api/vendas").withRel("vendas")
                ));
        return ResponseEntity.ok(model);
    }
}
