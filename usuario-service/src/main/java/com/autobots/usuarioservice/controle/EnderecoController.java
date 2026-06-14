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

import com.autobots.usuarioservice.dto.EnderecoRequest;
import com.autobots.usuarioservice.entidade.Endereco;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.hateoas.EnderecoAssembler;
import com.autobots.usuarioservice.repositorio.RepositorioEndereco;

@RestController
@RequestMapping("/api/enderecos")
public class EnderecoController {

    private final RepositorioEndereco repositorio;
    private final EnderecoAssembler assembler;

    public EnderecoController(RepositorioEndereco repositorio, EnderecoAssembler assembler) {
        this.repositorio = repositorio;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Endereco>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(repositorio.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Endereco>> buscar(@PathVariable Long id) {
        Endereco e = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado: " + id));
        return ResponseEntity.ok(assembler.toModel(e));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Endereco>> criar(@RequestBody @Valid EnderecoRequest body) {
        Endereco e = new Endereco();
        e.setEstado(body.getEstado());
        e.setCidade(body.getCidade());
        e.setBairro(body.getBairro());
        e.setRua(body.getRua());
        e.setNumero(body.getNumero());
        e.setCodigoPostal(body.getCodigoPostal());
        e.setInformacoesAdicionais(body.getInformacoesAdicionais());
        e = repositorio.save(e);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(e.getId()).toUri();
        return ResponseEntity.created(location).body(assembler.toModel(e));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Endereco>> atualizar(@PathVariable Long id,
                                               @RequestBody EnderecoRequest body) {
        Endereco e = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado: " + id));
        if (body.getEstado() != null) e.setEstado(body.getEstado());
        if (body.getCidade() != null) e.setCidade(body.getCidade());
        if (body.getBairro() != null) e.setBairro(body.getBairro());
        if (body.getRua() != null) e.setRua(body.getRua());
        if (body.getNumero() != null) e.setNumero(body.getNumero());
        if (body.getCodigoPostal() != null) e.setCodigoPostal(body.getCodigoPostal());
        if (body.getInformacoesAdicionais() != null) e.setInformacoesAdicionais(body.getInformacoesAdicionais());
        return ResponseEntity.ok(assembler.toModel(repositorio.save(e)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (repositorio.countUsuariosComEndereco(id) > 0) {
            throw new IllegalStateException(
                    "Endereço está vinculado a um ou mais usuários. Desassocie antes de remover.");
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
