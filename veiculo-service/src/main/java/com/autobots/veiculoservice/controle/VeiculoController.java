package com.autobots.veiculoservice.controle;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.hateoas.CollectionModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.veiculoservice.dto.VeiculoRequest;
import com.autobots.veiculoservice.dto.VeiculoResponse;
import com.autobots.veiculoservice.dto.VeiculoUpdateRequest;
import com.autobots.veiculoservice.hateoas.VeiculoAssembler;
import com.autobots.veiculoservice.servico.VeiculoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {

    private final VeiculoService service;
    private final VeiculoAssembler assembler;

    public VeiculoController(VeiculoService service, VeiculoAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<VeiculoResponse>> listar(
            @RequestParam(required = false) Long proprietarioId) {
        List<VeiculoResponse> lista = proprietarioId != null
                ? service.listarPorProprietario(proprietarioId)
                : service.listar();
        return ResponseEntity.ok(assembler.toCollectionModel(lista));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VeiculoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping
    public ResponseEntity<VeiculoResponse> criar(@RequestBody @Valid VeiculoRequest body) {
        VeiculoResponse resp = service.criar(body);
        assembler.toModel(resp);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(resp);
    }

    @PutMapping("/{id}")
    public ResponseEntity<VeiculoResponse> atualizar(
            @PathVariable Long id, @RequestBody VeiculoUpdateRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @PutMapping("/{id}/proprietario/{novoProprietarioId}")
    public ResponseEntity<VeiculoResponse> transferirProprietario(
            @PathVariable Long id, @PathVariable Long novoProprietarioId) {
        return ResponseEntity.ok(assembler.toModel(service.transferirProprietario(id, novoProprietarioId)));
    }

    @DeleteMapping("/{id}/proprietario")
    public ResponseEntity<Void> removerProprietario(@PathVariable Long id) {
        service.removerProprietario(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/proprietario")
    public ResponseEntity<Void> limparProprietario(@RequestParam Long usuarioId) {
        service.removerProprietarioPorUsuario(usuarioId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> contar(@RequestParam(required = false) Long proprietarioId) {
        long count = proprietarioId != null
                ? service.listarPorProprietario(proprietarioId).size()
                : service.listar().size();
        return ResponseEntity.ok(Map.of("count", count));
    }
}
