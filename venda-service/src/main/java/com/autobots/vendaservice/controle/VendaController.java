package com.autobots.vendaservice.controle;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.vendaservice.dto.VendaRequest;
import com.autobots.vendaservice.dto.VendaResponse;
import com.autobots.vendaservice.hateoas.VendaAssembler;
import com.autobots.vendaservice.servico.VendaService;

import jakarta.validation.Valid;

@RestController
public class VendaController {

    private final VendaService service;
    private final VendaAssembler assembler;

    public VendaController(VendaService service, VendaAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping("/api/vendas")
    public ResponseEntity<CollectionModel<VendaResponse>> listar(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long funcionarioId) {
        return ResponseEntity.ok(assembler.toCollectionModel(service.listar(clienteId, funcionarioId)));
    }

    @GetMapping("/api/vendas/{id}")
    public ResponseEntity<VendaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping("/api/vendas")
    public ResponseEntity<VendaResponse> criar(@RequestBody @Valid VendaRequest body) {
        VendaResponse resp = service.criar(body);
        assembler.toModel(resp);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(resp);
    }

    @PutMapping("/api/vendas/{id}")
    public ResponseEntity<VendaResponse> atualizar(
            @PathVariable Long id, @RequestBody VendaRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @DeleteMapping("/api/vendas/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/empresas/{empresaId}/vendas/{vendaId}")
    public ResponseEntity<VendaResponse> buscarVendaDaEmpresa(
            @PathVariable Long empresaId, @PathVariable Long vendaId) {
        VendaResponse v = assembler.toModel(service.buscar(vendaId));
        if (!empresaId.equals(v.getEmpresaId())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(v);
    }

    @PostMapping("/api/empresas/{empresaId}/vendas")
    public ResponseEntity<VendaResponse> criarVendaDaEmpresa(
            @PathVariable Long empresaId, @RequestBody @Valid VendaRequest body) {
        body.setEmpresaId(empresaId);
        VendaResponse resp = service.criar(body);
        assembler.toModel(resp);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/empresas/{eId}/vendas/{id}")
                .buildAndExpand(empresaId, resp.getId()).toUri();
        return ResponseEntity.created(location).body(resp);
    }

    @PostMapping("/api/empresas/{empresaId}/vendas/{vendaId}")
    public ResponseEntity<Void> associarVendaEmpresa(
            @PathVariable Long empresaId, @PathVariable Long vendaId) {
        service.associarEmpresa(vendaId, empresaId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/empresas/{empresaId}/vendas/{vendaId}")
    public ResponseEntity<Void> desassociarVendaEmpresa(
            @PathVariable Long empresaId, @PathVariable Long vendaId) {
        service.desassociarEmpresa(vendaId, empresaId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/empresas/{empresaId}/vendas")
    public ResponseEntity<CollectionModel<VendaResponse>> listarPorEmpresa(
            @PathVariable Long empresaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        List<VendaResponse> lista = service.listarPorEmpresa(empresaId, dataInicio, dataFim);
        return ResponseEntity.ok(assembler.toCollectionModel(lista));
    }

    @GetMapping("/api/empresas/{empresaId}/veiculos")
    public ResponseEntity<List<Map<String, Object>>> listarVeiculosPorEmpresa(
            @PathVariable Long empresaId) {
        return ResponseEntity.ok(service.listarVeiculosPorEmpresa(empresaId));
    }

    @GetMapping("/api/vendas/count")
    public ResponseEntity<Map<String, Long>> contar(
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long funcionarioId,
            @RequestParam(required = false) Long veiculoId) {
        long count = 0;
        if (empresaId != null)     count = service.contarPorEmpresa(empresaId);
        else if (clienteId != null)     count = service.contarPorCliente(clienteId);
        else if (funcionarioId != null) count = service.contarPorFuncionario(funcionarioId);
        else if (veiculoId != null)     count = service.contarPorVeiculo(veiculoId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @GetMapping("/api/vendas/existe")
    public ResponseEntity<Map<String, Object>> existe(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long funcionarioId,
            @RequestParam(required = false) Long veiculoId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long empresaId) {
        boolean existe = false;
        if (veiculoId != null && "ABERTA".equals(status)) {
            existe = service.existeVendaAbertaComVeiculo(veiculoId);
        } else if (clienteId != null) {
            existe = service.contarPorCliente(clienteId) > 0;
        } else if (funcionarioId != null) {
            existe = service.contarPorFuncionario(funcionarioId) > 0;
        } else if (veiculoId != null) {
            existe = service.contarPorVeiculo(veiculoId) > 0;
        } else if (empresaId != null) {
            existe = service.contarPorEmpresa(empresaId) > 0;
        }
        return ResponseEntity.ok(Map.of("existe", existe));
    }

    @GetMapping("/api/vendas/mercadorias/{mercadoriaId}/count")
    public ResponseEntity<Map<String, Long>> contarItensMercadoria(@PathVariable Long mercadoriaId) {
        return ResponseEntity.ok(Map.of("count", service.contarItensMercadoria(mercadoriaId)));
    }

    @GetMapping("/api/vendas/servicos/{servicoId}/count")
    public ResponseEntity<Map<String, Long>> contarItensServico(@PathVariable Long servicoId) {
        return ResponseEntity.ok(Map.of("count", service.contarItensServico(servicoId)));
    }
}
