package com.autobots.usuarioservice.controle;

import java.net.URI;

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

import com.autobots.usuarioservice.dto.EmailRequest;
import com.autobots.usuarioservice.entidade.Email;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.hateoas.EmailAssembler;
import com.autobots.usuarioservice.repositorio.RepositorioEmail;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final RepositorioEmail repositorio;
    private final EmailAssembler assembler;

    public EmailController(RepositorioEmail repositorio, EmailAssembler assembler) {
        this.repositorio = repositorio;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Email>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(repositorio.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Email>> buscar(@PathVariable Long id) {
        Email e = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Email não encontrado: " + id));
        return ResponseEntity.ok(assembler.toModel(e));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Email>> criar(@RequestBody @Valid EmailRequest body) {
        Email e = new Email();
        e.setEndereco(normalizar(body.getEndereco()));
        e = repositorio.save(e);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(e.getId()).toUri();
        return ResponseEntity.created(location).body(assembler.toModel(e));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Email>> atualizar(@PathVariable Long id,
                                            @RequestBody @Valid EmailRequest body) {
        Email e = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Email não encontrado: " + id));
        if (body.getEndereco() != null) e.setEndereco(normalizar(body.getEndereco()));
        return ResponseEntity.ok(assembler.toModel(repositorio.save(e)));
    }

    private String normalizar(String endereco) {
        return endereco != null ? endereco.trim().toLowerCase() : null;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (repositorio.countUsuariosComEmail(id) > 0) {
            throw new IllegalStateException(
                    "Email está associado a um ou mais usuários. Desassocie antes de remover.");
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
