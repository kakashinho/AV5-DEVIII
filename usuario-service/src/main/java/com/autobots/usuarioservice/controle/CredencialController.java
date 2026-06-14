package com.autobots.usuarioservice.controle;

import java.net.URI;
import java.time.LocalDateTime;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.usuarioservice.dto.CredencialRequest;
import com.autobots.usuarioservice.dto.CredencialResponse;
import com.autobots.usuarioservice.entidade.Credencial;
import com.autobots.usuarioservice.entidade.CredencialCodigoBarra;
import com.autobots.usuarioservice.entidade.CredencialUsuarioSenha;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.hateoas.CredencialAssembler;
import com.autobots.usuarioservice.repositorio.RepositorioCredencial;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/credenciais")
public class CredencialController {

    private final RepositorioCredencial repositorio;
    private final PasswordEncoder encoder;
    private final CredencialAssembler assembler;

    public CredencialController(RepositorioCredencial repositorio, PasswordEncoder encoder,
                                CredencialAssembler assembler) {
        this.repositorio = repositorio;
        this.encoder = encoder;
        this.assembler = assembler;
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<CredencialResponse>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(
                repositorio.findAll().stream().map(this::toResponse).toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<CredencialResponse>> buscar(@PathVariable Long id) {
        Credencial c = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + id));
        return ResponseEntity.ok(assembler.toModel(toResponse(c)));
    }

    @PostMapping
    public ResponseEntity<EntityModel<CredencialResponse>> criar(@RequestBody @Valid CredencialRequest body) {
        if ("USUARIO_SENHA".equalsIgnoreCase(body.getTipo())) {
            if (body.getNomeUsuario() == null || body.getNomeUsuario().isBlank())
                throw new IllegalArgumentException("nomeUsuario é obrigatório para tipo USUARIO_SENHA.");
            if (body.getSenha() == null || body.getSenha().isBlank())
                throw new IllegalArgumentException("senha é obrigatória para tipo USUARIO_SENHA.");
        } else if ("CODIGO_BARRA".equalsIgnoreCase(body.getTipo())) {
            if (body.getCodigo() == null)
                throw new IllegalArgumentException("codigo é obrigatório para tipo CODIGO_BARRA.");
        } else {
            throw new IllegalArgumentException(
                "Tipo de credencial inválido: '" + body.getTipo() + "'. Use USUARIO_SENHA ou CODIGO_BARRA.");
        }
        Credencial c;
        if ("CODIGO_BARRA".equalsIgnoreCase(body.getTipo())) {
            CredencialCodigoBarra cb = new CredencialCodigoBarra();
            cb.setCodigo(body.getCodigo() != null ? body.getCodigo() : 0L);
            cb.setCriacao(LocalDateTime.now());
            cb.setInativo(false);
            c = repositorio.save(cb);
        } else {
            CredencialUsuarioSenha cs = new CredencialUsuarioSenha();
            if (body.getNomeUsuario() != null && repositorio.existsByNomeUsuario(body.getNomeUsuario())) {
                throw new IllegalStateException("Nome de usuário '" + body.getNomeUsuario() + "' já está em uso.");
            }
            cs.setNomeUsuario(body.getNomeUsuario());
            cs.setSenha(encoder.encode(body.getSenha()));
            cs.setCriacao(LocalDateTime.now());
            cs.setInativo(false);
            c = repositorio.save(cs);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(c.getId()).toUri();
        return ResponseEntity.created(location).body(assembler.toModel(toResponse(c)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<CredencialResponse>> atualizar(@PathVariable Long id,
                                                         @RequestBody CredencialRequest body) {
        Credencial c = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + id));
        if (c instanceof CredencialUsuarioSenha cs) {
            if (body.getNomeUsuario() != null && !body.getNomeUsuario().equals(cs.getNomeUsuario())) {
                if (!cs.isInativo() && repositorio.countUsuariosComCredencial(id) > 0) {
                    throw new IllegalStateException(
                            "Não é possível alterar o nome de usuário de uma credencial ativa.");
                }
                cs.setNomeUsuario(body.getNomeUsuario());
            }
            if (body.getSenha() != null) cs.setSenha(encoder.encode(body.getSenha()));
            if (body.getInativo() != null) cs.setInativo(body.getInativo());
        } else if (c instanceof CredencialCodigoBarra cb) {
            if (body.getCodigo() != null && !body.getCodigo().equals(cb.getCodigo())) {
                if (!cb.isInativo() && repositorio.countUsuariosComCredencial(id) > 0) {
                    throw new IllegalStateException(
                            "Não é possível alterar o código de uma credencial ativa.");
                }
                cb.setCodigo(body.getCodigo());
            }
            if (body.getInativo() != null) cb.setInativo(body.getInativo());
        }
        return ResponseEntity.ok(assembler.toModel(toResponse(repositorio.save(c))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (repositorio.countUsuariosComCredencial(id) > 0) {
            throw new IllegalStateException("Credencial está associada a um usuário. Desassocie primeiro.");
        }
        repositorio.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private CredencialResponse toResponse(Credencial c) {
        CredencialResponse r = new CredencialResponse();
        r.setId(c.getId());
        r.setCriacao(c.getCriacao());
        r.setUltimoAcesso(c.getUltimoAcesso());
        r.setInativo(c.isInativo());
        if (c instanceof CredencialUsuarioSenha cs) {
            r.setTipo("USUARIO_SENHA");
            r.setNomeUsuario(cs.getNomeUsuario());
        } else {
            r.setTipo("CODIGO_BARRA");
        }
        return r;
    }
}
