package com.autobots.catalogoservice.controle;

import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.catalogoservice.dto.EstoqueRequest;
import com.autobots.catalogoservice.dto.MercadoriaRequest;
import com.autobots.catalogoservice.dto.MercadoriaResponse;
import com.autobots.catalogoservice.hateoas.MercadoriaAssembler;
import com.autobots.catalogoservice.servico.MercadoriaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/mercadorias")
public class MercadoriaController {

    private final MercadoriaService service;
    private final MercadoriaAssembler assembler;

    @Value("${internal.token}")
    private String internalToken;

    public MercadoriaController(MercadoriaService service, MercadoriaAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<MercadoriaResponse>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(service.listar()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<MercadoriaResponse>> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping
    public ResponseEntity<EntityModel<MercadoriaResponse>> criar(@RequestBody @Valid MercadoriaRequest body) {
        MercadoriaResponse response = service.criar(body);
        EntityModel<MercadoriaResponse> model = assembler.toModel(response);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<MercadoriaResponse>> atualizar(@PathVariable Long id,
                                                                      @RequestBody MercadoriaRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/estoque")
    public ResponseEntity<EntityModel<MercadoriaResponse>> ajustarEstoque(@PathVariable Long id,
                                                                           @RequestBody @Valid EstoqueRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.ajustarEstoque(id, body)));
    }
    
    @PatchMapping("/interno/{id}/estoque")
    public ResponseEntity<EntityModel<MercadoriaResponse>> ajustarEstoqueInterno(
            @PathVariable Long id,
            @RequestBody @Valid EstoqueRequest body,
            @RequestHeader(value = "X-Internal-Token", required = false) String tokenInterno) {
        if (tokenInterno == null || !tokenInterno.equals(internalToken)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(assembler.toModel(service.ajustarEstoque(id, body)));
    }

    @PatchMapping("/{id}/empresa")
    public ResponseEntity<EntityModel<MercadoriaResponse>> atualizarEmpresa(@PathVariable Long id,
                                                                              @RequestBody Map<String, Object> body) {
        Long empresaId = body.get("empresaId") != null ? ((Number) body.get("empresaId")).longValue() : null;
        return ResponseEntity.ok(assembler.toModel(service.atualizarEmpresa(id, empresaId)));
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> contar(@RequestParam Long empresaId) {
        return ResponseEntity.ok(Map.of("count", service.contar(empresaId)));
    }
}
