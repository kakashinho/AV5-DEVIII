package com.autobots.catalogoservice.controle;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.catalogoservice.dto.ServicoRequest;
import com.autobots.catalogoservice.dto.ServicoResponse;
import com.autobots.catalogoservice.hateoas.ServicoAssembler;
import com.autobots.catalogoservice.servico.ServicoService;

@RestController
@RequestMapping("/api/servicos")
public class ServicoController {

    private final ServicoService service;
    private final ServicoAssembler assembler;

    public ServicoController(ServicoService service, ServicoAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ServicoResponse>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(service.listar()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<ServicoResponse>> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping
    public ResponseEntity<EntityModel<ServicoResponse>> criar(@RequestBody @Valid ServicoRequest body) {
        ServicoResponse response = service.criar(body);
        EntityModel<ServicoResponse> model = assembler.toModel(response);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<ServicoResponse>> atualizar(@PathVariable Long id,
                                                                   @RequestBody ServicoRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/empresa")
    public ResponseEntity<EntityModel<ServicoResponse>> atualizarEmpresa(@PathVariable Long id,
                                                                           @RequestBody Map<String, Object> body) {
        Long empresaId = body.get("empresaId") != null ? ((Number) body.get("empresaId")).longValue() : null;
        return ResponseEntity.ok(assembler.toModel(service.atualizarEmpresa(id, empresaId)));
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> contar(@RequestParam Long empresaId) {
        return ResponseEntity.ok(Map.of("count", service.contar(empresaId)));
    }
}
