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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.catalogoservice.dto.MercadoriaRequest;
import com.autobots.catalogoservice.dto.ServicoRequest;

import com.autobots.catalogoservice.dto.MercadoriaResponse;
import com.autobots.catalogoservice.dto.ServicoResponse;
import com.autobots.catalogoservice.hateoas.MercadoriaAssembler;
import com.autobots.catalogoservice.hateoas.ServicoAssembler;
import com.autobots.catalogoservice.repositorio.RepositorioMercadoria;
import com.autobots.catalogoservice.repositorio.RepositorioServico;
import com.autobots.catalogoservice.servico.MercadoriaService;
import com.autobots.catalogoservice.servico.ServicoService;

@RestController
@RequestMapping("/api/empresas/{empresaId}")
public class CatalogoEmpresaController {

    private final MercadoriaService mercadoriaService;
    private final ServicoService servicoService;
    private final MercadoriaAssembler mercadoriaAssembler;
    private final ServicoAssembler servicoAssembler;
    private final RepositorioMercadoria repositorioMercadoria;
    private final RepositorioServico repositorioServico;

    public CatalogoEmpresaController(MercadoriaService mercadoriaService,
                                      ServicoService servicoService,
                                      MercadoriaAssembler mercadoriaAssembler,
                                      ServicoAssembler servicoAssembler,
                                      RepositorioMercadoria repositorioMercadoria,
                                      RepositorioServico repositorioServico) {
        this.mercadoriaService = mercadoriaService;
        this.servicoService = servicoService;
        this.mercadoriaAssembler = mercadoriaAssembler;
        this.servicoAssembler = servicoAssembler;
        this.repositorioMercadoria = repositorioMercadoria;
        this.repositorioServico = repositorioServico;
    }

    @GetMapping("/mercadorias")
    public ResponseEntity<CollectionModel<EntityModel<MercadoriaResponse>>> listarMercadorias(
            @PathVariable Long empresaId) {
        List<MercadoriaResponse> lista = mercadoriaService.listarPorEmpresa(empresaId);
        return ResponseEntity.ok(mercadoriaAssembler.toCollectionModel(lista));
    }

    @GetMapping("/servicos")
    public ResponseEntity<CollectionModel<EntityModel<ServicoResponse>>> listarServicos(
            @PathVariable Long empresaId) {
        List<ServicoResponse> lista = servicoService.listarPorEmpresa(empresaId);
        return ResponseEntity.ok(servicoAssembler.toCollectionModel(lista));
    }

    @GetMapping("/mercadorias/count")
    public ResponseEntity<Map<String, Long>> contarMercadorias(@PathVariable Long empresaId) {
        return ResponseEntity.ok(Map.of("total", repositorioMercadoria.countByEmpresaId(empresaId)));
    }

    @GetMapping("/servicos/count")
    public ResponseEntity<Map<String, Long>> contarServicos(@PathVariable Long empresaId) {
        return ResponseEntity.ok(Map.of("total", repositorioServico.countByEmpresaId(empresaId)));
    }

    @DeleteMapping("/mercadorias/{mid}")
    public ResponseEntity<EntityModel<MercadoriaResponse>> desassociarMercadoria(
            @PathVariable Long empresaId, @PathVariable Long mid) {
        MercadoriaResponse r = mercadoriaService.desassociarDeEmpresa(mid);
        return ResponseEntity.ok(mercadoriaAssembler.toModel(r));
    }

    @DeleteMapping("/servicos/{sid}")
    public ResponseEntity<EntityModel<ServicoResponse>> desassociarServico(
            @PathVariable Long empresaId, @PathVariable Long sid) {
        ServicoResponse r = servicoService.desassociarDeEmpresa(sid);
        return ResponseEntity.ok(servicoAssembler.toModel(r));
    }

    @PatchMapping("/mercadorias/desassociar")
    public ResponseEntity<Void> desassociarTodasMercadorias(@PathVariable Long empresaId) {
        mercadoriaService.desassociarEmpresa(empresaId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/servicos/desassociar")
    public ResponseEntity<Void> desassociarTodosServicos(@PathVariable Long empresaId) {
        servicoService.desassociarEmpresa(empresaId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mercadorias")
    public ResponseEntity<EntityModel<MercadoriaResponse>> criarMercadoria(
            @PathVariable Long empresaId,
            @RequestBody @Valid MercadoriaRequest body) {
        body.setEmpresaId(empresaId);
        MercadoriaResponse resp = mercadoriaService.criar(body);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/mercadorias/{id}")
                .buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(mercadoriaAssembler.toModel(resp));
    }

    @PostMapping("/mercadorias/{mid}")
    public ResponseEntity<EntityModel<MercadoriaResponse>> associarMercadoria(
            @PathVariable Long empresaId, @PathVariable Long mid) {
        MercadoriaResponse resp = mercadoriaService.atualizarEmpresa(mid, empresaId);
        return ResponseEntity.ok(mercadoriaAssembler.toModel(resp));
    }

    @PostMapping("/servicos")
    public ResponseEntity<EntityModel<ServicoResponse>> criarServico(
            @PathVariable Long empresaId,
            @RequestBody @Valid ServicoRequest body) {
        body.setEmpresaId(empresaId);
        ServicoResponse resp = servicoService.criar(body);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/servicos/{id}")
                .buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(servicoAssembler.toModel(resp));
    }

    @PostMapping("/servicos/{sid}")
    public ResponseEntity<EntityModel<ServicoResponse>> associarServico(
            @PathVariable Long empresaId, @PathVariable Long sid) {
        ServicoResponse resp = servicoService.atualizarEmpresa(sid, empresaId);
        return ResponseEntity.ok(servicoAssembler.toModel(resp));
    }
}
