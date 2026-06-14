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

import com.autobots.usuarioservice.dto.DocumentoRequest;
import com.autobots.usuarioservice.entidade.Documento;
import com.autobots.usuarioservice.enumeracao.TipoDocumento;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.hateoas.DocumentoAssembler;
import com.autobots.usuarioservice.repositorio.RepositorioDocumento;
import com.autobots.usuarioservice.util.DocumentoUtil;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/documentos")
public class DocumentoController {

    private final RepositorioDocumento repositorio;
    private final DocumentoAssembler assembler;

    public DocumentoController(RepositorioDocumento repositorio, DocumentoAssembler assembler) {
        this.repositorio = repositorio;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Documento>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(repositorio.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Documento>> buscar(@PathVariable Long id) {
        Documento d = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado: " + id));
        return ResponseEntity.ok(assembler.toModel(d));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Documento>> criar(@RequestBody @Valid DocumentoRequest body) {
        Documento d = new Documento();
        String numeroNormalizado = DocumentoUtil.normalizar(body.getNumero());
        DocumentoUtil.validarNumero(body.getTipo(), numeroNormalizado);
        if (repositorio.existsByTipoAndNumero(body.getTipo(), numeroNormalizado)) {
            throw new IllegalStateException(
                    "Já existe um documento " + body.getTipo() + " com o número " + numeroNormalizado + ".");
        }
        d.setTipo(body.getTipo());
        d.setNumero(numeroNormalizado);
        d.setDataEmissao(body.getDataEmissao());
        d = repositorio.save(d);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(d.getId()).toUri();
        return ResponseEntity.created(location).body(assembler.toModel(d));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Documento>> atualizar(@PathVariable Long id,
                                                @RequestBody DocumentoRequest body) {
        Documento d = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado: " + id));
        if (body.getTipo() != null && !body.getTipo().equals(d.getTipo())) {
            if (repositorio.countUsuariosComDocumento(id) > 0) {
                throw new IllegalStateException(
                        "O tipo de documento não pode ser alterado enquanto estiver associado a um usuário.");
            }
            d.setTipo(body.getTipo());
        }
        if (body.getNumero() != null) {
            String normalizado = DocumentoUtil.normalizar(body.getNumero());
            TipoDocumento tipoEfetivo = body.getTipo() != null ? body.getTipo() : d.getTipo();
            DocumentoUtil.validarNumero(tipoEfetivo, normalizado);
            if (repositorio.existsByTipoAndNumeroAndIdNot(tipoEfetivo, normalizado, id)) {
                throw new IllegalStateException(
                        "Já existe um documento " + tipoEfetivo + " com o número " + normalizado + ".");
            }
            d.setNumero(normalizado);
        }
        if (body.getDataEmissao() != null) d.setDataEmissao(body.getDataEmissao());
        return ResponseEntity.ok(assembler.toModel(repositorio.save(d)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (repositorio.countUsuariosComDocumento(id) > 0) {
            throw new IllegalStateException(
                    "Documento está associado a um ou mais usuários. Desassocie antes de remover.");
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
