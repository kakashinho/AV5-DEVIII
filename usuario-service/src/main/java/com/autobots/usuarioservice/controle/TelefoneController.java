package com.autobots.usuarioservice.controle;

import java.net.URI;

import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.usuarioservice.dto.TelefoneRequest;
import com.autobots.usuarioservice.entidade.Telefone;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.hateoas.TelefoneAssembler;
import com.autobots.usuarioservice.repositorio.RepositorioTelefone;

@RestController
@RequestMapping("/api/telefones")
public class TelefoneController {

    private final RepositorioTelefone repositorio;
    private final TelefoneAssembler assembler;

    public TelefoneController(RepositorioTelefone repositorio, TelefoneAssembler assembler) {
        this.repositorio = repositorio;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Telefone>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(repositorio.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Telefone>> buscar(@PathVariable Long id) {
        Telefone t = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Telefone não encontrado: " + id));
        return ResponseEntity.ok(assembler.toModel(t));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Telefone>> criar(@RequestBody @Valid TelefoneRequest body) {
        Telefone t = new Telefone();
        t.setDdd(body.getDdd());
        t.setNumero(body.getNumero());
        t = repositorio.save(t);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(t.getId()).toUri();
        return ResponseEntity.created(location).body(assembler.toModel(t));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Telefone>> atualizar(@PathVariable Long id,
                                               @RequestBody TelefoneRequest body) {
        Telefone t = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Telefone não encontrado: " + id));
        if (body.getDdd() != null) t.setDdd(body.getDdd());
        if (body.getNumero() != null) t.setNumero(body.getNumero());
        return ResponseEntity.ok(assembler.toModel(repositorio.save(t)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (repositorio.countUsuariosComTelefone(id) > 0) {
            throw new IllegalStateException(
                    "Telefone está associado a um ou mais usuários. Desassocie antes de remover.");
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
