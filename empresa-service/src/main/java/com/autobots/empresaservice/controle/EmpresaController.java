package com.autobots.empresaservice.controle;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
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

import com.autobots.empresaservice.dto.EmpresaRequest;
import com.autobots.empresaservice.dto.EmpresaResponse;
import com.autobots.empresaservice.dto.EmpresaUpdateRequest;
import com.autobots.empresaservice.dto.EnderecoRequest;
import com.autobots.empresaservice.hateoas.EmpresaAssembler;
import com.autobots.empresaservice.servico.EmpresaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/empresas")
public class EmpresaController {

    private final EmpresaService service;
    private final EmpresaAssembler assembler;

    public EmpresaController(EmpresaService service, EmpresaAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<EmpresaResponse>>> listar() {
        List<EmpresaResponse> lista = service.listar();
        return ResponseEntity.ok(assembler.toCollectionModel(lista));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<EmpresaResponse>> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping
    public ResponseEntity<EntityModel<EmpresaResponse>> criar(@RequestBody @Valid EmpresaRequest body) {
        EmpresaResponse response = service.criar(body);
        EntityModel<EmpresaResponse> model = assembler.toModel(response);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest().path("/{id}")
                .buildAndExpand(response.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<EmpresaResponse>> atualizar(@PathVariable Long id,
                                                                   @RequestBody @Valid EmpresaUpdateRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/endereco")
    public ResponseEntity<EntityModel<EmpresaResponse>> definirEndereco(
            @PathVariable Long id, @RequestBody @Valid EnderecoRequest body) {
        EmpresaResponse resp = service.definirEndereco(id, body);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().buildAndExpand().toUri();
        return ResponseEntity.created(location).body(assembler.toModel(resp));
    }

    @DeleteMapping("/{id}/endereco")
    public ResponseEntity<Void> removerEndereco(@PathVariable Long id) {
        service.removerEndereco(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/telefones/{tid}")
    public ResponseEntity<Void> associarTelefone(@PathVariable Long id,
                                                  @PathVariable Long tid) {
        service.associarTelefone(id, tid);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/telefones/{tid}")
    public ResponseEntity<Void> removerTelefone(@PathVariable Long id,
                                                 @PathVariable Long tid) {
        service.removerTelefone(id, tid);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/usuarios")
    public ResponseEntity<List<Map<String, Object>>> listarUsuarios(
            @PathVariable Long id,
            @RequestParam(required = false) String perfil) {
        return ResponseEntity.ok(service.listarUsuarios(id, perfil));
    }

    @PostMapping("/{id}/usuarios/{usuarioId}")
    public ResponseEntity<Void> associarUsuario(@PathVariable Long id,
                                                 @PathVariable Long usuarioId) {
        service.associarUsuario(id, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/usuarios/{usuarioId}")
    public ResponseEntity<Void> desassociarUsuario(@PathVariable Long id,
                                                    @PathVariable Long usuarioId) {
        service.desassociarUsuario(id, usuarioId);
        return ResponseEntity.noContent().build();
    }
}
