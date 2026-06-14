package com.autobots.usuarioservice.controle;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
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

import com.autobots.usuarioservice.dto.AssociacaoCredencialRequest;
import com.autobots.usuarioservice.dto.AssociacaoDocumentoRequest;
import com.autobots.usuarioservice.dto.AssociacaoEmailRequest;
import com.autobots.usuarioservice.dto.AssociacaoTelefoneRequest;
import com.autobots.usuarioservice.dto.CredencialRequest;
import com.autobots.usuarioservice.dto.CredencialResponse;
import com.autobots.usuarioservice.dto.DocumentoRequest;
import com.autobots.usuarioservice.dto.DocumentoResponse;
import com.autobots.usuarioservice.dto.EmailRequest;
import com.autobots.usuarioservice.dto.EmailResponse;
import com.autobots.usuarioservice.dto.EnderecoRequest;
import com.autobots.usuarioservice.dto.EnderecoResponse;
import com.autobots.usuarioservice.dto.TelefoneRequest;
import com.autobots.usuarioservice.dto.TelefoneResponse;
import com.autobots.usuarioservice.dto.UsuarioRequest;
import com.autobots.usuarioservice.dto.UsuarioResponse;
import com.autobots.usuarioservice.dto.UsuarioUpdateRequest;
import com.autobots.usuarioservice.enumeracao.PerfilUsuario;
import com.autobots.usuarioservice.hateoas.UsuarioAssembler;
import com.autobots.usuarioservice.servico.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class UsuarioController {

    private final UsuarioService service;
    private final UsuarioAssembler assembler;

    public UsuarioController(UsuarioService service, UsuarioAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping("/empresas/{empresaId}/usuarios")
    public ResponseEntity<CollectionModel<EntityModel<UsuarioResponse>>> listarPorEmpresa(
            @PathVariable Long empresaId,
            @RequestParam(required = false) String perfil) {
        PerfilUsuario p = null;
        if (perfil != null) {
            try { p = PerfilUsuario.valueOf(perfil); }
            catch (IllegalArgumentException e) { return ResponseEntity.badRequest().build(); }
        }
        List<UsuarioResponse> lista = service.listarPorEmpresa(empresaId, p);
        CollectionModel<EntityModel<UsuarioResponse>> col = assembler.toCollectionModel(lista);
        return ResponseEntity.ok(col);
    }

    @GetMapping("/empresas/{empresaId}/usuarios/count")
    public ResponseEntity<Map<String, Long>> contarPorEmpresa(@PathVariable Long empresaId) {
        return ResponseEntity.ok(Map.of("count", service.contarPorEmpresa(empresaId)));
    }

    @PostMapping("/empresas/{empresaId}/usuarios/desassociar")
    public ResponseEntity<Void> desassociarEmpresa(@PathVariable Long empresaId) {
        service.desassociarEmpresa(empresaId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios")
    public ResponseEntity<CollectionModel<EntityModel<UsuarioResponse>>> listar() {
        return ResponseEntity.ok(assembler.toCollectionModel(service.listar()));
    }

    @GetMapping("/usuarios/{id}")
    public ResponseEntity<EntityModel<UsuarioResponse>> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.buscar(id)));
    }

    @PostMapping("/usuarios")
    public ResponseEntity<EntityModel<UsuarioResponse>> criar(@RequestBody @Valid UsuarioRequest body) {
        UsuarioResponse resp = service.criar(body);
        EntityModel<UsuarioResponse> model = assembler.toModel(resp);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/usuarios/{id}")
    public ResponseEntity<EntityModel<UsuarioResponse>> atualizar(
            @PathVariable Long id, @RequestBody UsuarioUpdateRequest body) {
        return ResponseEntity.ok(assembler.toModel(service.atualizar(id, body)));
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/telefones")
    public ResponseEntity<CollectionModel<EntityModel<TelefoneResponse>>> listarTelefones(@PathVariable Long id) {
        List<TelefoneResponse> lista = service.listarTelefones(id);
        List<EntityModel<TelefoneResponse>> modelos = lista.stream()
            .map(t -> EntityModel.of(t,
                linkTo(methodOn(UsuarioController.class).listarTelefones(id)).withSelfRel(),
                Link.of(linkTo(methodOn(UsuarioController.class).removerTelefone(id, t.getId())).toUri().toString()).withRel("remover"),
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario")
            )).toList();
        CollectionModel<EntityModel<TelefoneResponse>> col = CollectionModel.of(modelos,
            linkTo(methodOn(UsuarioController.class).listarTelefones(id)).withSelfRel(),
            linkTo(methodOn(UsuarioController.class).adicionarTelefone(id, null)).withRel("adicionar")
        );
        return ResponseEntity.ok(col);
    }

    @PostMapping("/usuarios/{id}/telefones")
    public ResponseEntity<EntityModel<TelefoneResponse>> adicionarTelefone(
            @PathVariable Long id, @RequestBody @Valid AssociacaoTelefoneRequest body) {
        TelefoneResponse resp = service.adicionarTelefone(id, body);
        EntityModel<TelefoneResponse> model = EntityModel.of(resp,
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario"),
                linkTo(methodOn(UsuarioController.class).listarTelefones(id)).withRel("todos-telefones"),
                Link.of(linkTo(methodOn(UsuarioController.class)
                        .removerTelefone(id, resp.getId())).toUri().toString()).withRel("remover"));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{tid}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/usuarios/{id}/telefones/{tid}")
    public ResponseEntity<TelefoneResponse> atualizarTelefone(
            @PathVariable Long id, @PathVariable Long tid, @RequestBody TelefoneRequest body) {
        return ResponseEntity.ok(service.atualizarTelefone(id, tid, body));
    }

    @DeleteMapping("/usuarios/{id}/telefones/{tid}")
    public ResponseEntity<Void> removerTelefone(@PathVariable Long id, @PathVariable Long tid) {
        service.removerTelefone(id, tid);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/emails")
    public ResponseEntity<CollectionModel<EntityModel<EmailResponse>>> listarEmails(@PathVariable Long id) {
        List<EmailResponse> lista = service.listarEmails(id);
        List<EntityModel<EmailResponse>> modelos = lista.stream()
            .map(e -> EntityModel.of(e,
                linkTo(methodOn(UsuarioController.class).listarEmails(id)).withSelfRel(),
                Link.of(linkTo(methodOn(UsuarioController.class).removerEmail(id, e.getId())).toUri().toString()).withRel("remover"),
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario")
            )).toList();
        CollectionModel<EntityModel<EmailResponse>> col = CollectionModel.of(modelos,
            linkTo(methodOn(UsuarioController.class).listarEmails(id)).withSelfRel(),
            linkTo(methodOn(UsuarioController.class).adicionarEmail(id, null)).withRel("adicionar")
        );
        return ResponseEntity.ok(col);
    }

    @PostMapping("/usuarios/{id}/emails")
    public ResponseEntity<EntityModel<EmailResponse>> adicionarEmail(
            @PathVariable Long id, @RequestBody @Valid AssociacaoEmailRequest body) {
        EmailResponse resp = service.adicionarEmail(id, body);
        EntityModel<EmailResponse> model = EntityModel.of(resp,
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario"),
                linkTo(methodOn(UsuarioController.class).listarEmails(id)).withRel("todos-emails"),
                Link.of(linkTo(methodOn(UsuarioController.class)
                        .removerEmail(id, resp.getId())).toUri().toString()).withRel("remover"));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{eid}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/usuarios/{id}/emails/{eid}")
    public ResponseEntity<EmailResponse> atualizarEmail(
            @PathVariable Long id, @PathVariable Long eid, @RequestBody @Valid EmailRequest body) {
        return ResponseEntity.ok(service.atualizarEmail(id, eid, body));
    }

    @DeleteMapping("/usuarios/{id}/emails/{eid}")
    public ResponseEntity<Void> removerEmail(@PathVariable Long id, @PathVariable Long eid) {
        service.removerEmail(id, eid);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/documentos")
    public ResponseEntity<CollectionModel<EntityModel<DocumentoResponse>>> listarDocumentos(@PathVariable Long id) {
        List<DocumentoResponse> lista = service.listarDocumentos(id);
        List<EntityModel<DocumentoResponse>> modelos = lista.stream()
            .map(d -> EntityModel.of(d,
                linkTo(methodOn(UsuarioController.class).listarDocumentos(id)).withSelfRel(),
                Link.of(linkTo(methodOn(UsuarioController.class).removerDocumento(id, d.getId())).toUri().toString()).withRel("remover"),
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario")
            )).toList();
        CollectionModel<EntityModel<DocumentoResponse>> col = CollectionModel.of(modelos,
            linkTo(methodOn(UsuarioController.class).listarDocumentos(id)).withSelfRel(),
            linkTo(methodOn(UsuarioController.class).adicionarDocumento(id, null)).withRel("adicionar")
        );
        return ResponseEntity.ok(col);
    }

    @PostMapping("/usuarios/{id}/documentos")
    public ResponseEntity<EntityModel<DocumentoResponse>> adicionarDocumento(
            @PathVariable Long id, @RequestBody @Valid AssociacaoDocumentoRequest body) {
        DocumentoResponse resp = service.adicionarDocumento(id, body);
        EntityModel<DocumentoResponse> model = EntityModel.of(resp,
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario"),
                linkTo(methodOn(UsuarioController.class).listarDocumentos(id)).withRel("todos-documentos"),
                Link.of(linkTo(methodOn(UsuarioController.class)
                        .removerDocumento(id, resp.getId())).toUri().toString()).withRel("remover"));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{did}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/usuarios/{id}/documentos/{did}")
    public ResponseEntity<DocumentoResponse> atualizarDocumento(
            @PathVariable Long id, @PathVariable Long did, @RequestBody DocumentoRequest body) {
        return ResponseEntity.ok(service.atualizarDocumento(id, did, body));
    }

    @DeleteMapping("/usuarios/{id}/documentos/{did}")
    public ResponseEntity<Void> removerDocumento(@PathVariable Long id, @PathVariable Long did) {
        service.removerDocumento(id, did);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/credenciais")
    public ResponseEntity<CollectionModel<EntityModel<CredencialResponse>>> listarCredenciais(@PathVariable Long id) {
        List<CredencialResponse> lista = service.listarCredenciais(id);
        List<EntityModel<CredencialResponse>> modelos = lista.stream()
            .map(c -> EntityModel.of(c,
                linkTo(methodOn(UsuarioController.class).listarCredenciais(id)).withSelfRel(),
                Link.of(linkTo(methodOn(UsuarioController.class).removerCredencial(id, c.getId())).toUri().toString()).withRel("remover"),
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario")
            )).toList();
        CollectionModel<EntityModel<CredencialResponse>> col = CollectionModel.of(modelos,
            linkTo(methodOn(UsuarioController.class).listarCredenciais(id)).withSelfRel(),
            linkTo(methodOn(UsuarioController.class).adicionarCredencial(id, null)).withRel("adicionar")
        );
        return ResponseEntity.ok(col);
    }

    @PostMapping("/usuarios/{id}/credenciais")
    public ResponseEntity<EntityModel<CredencialResponse>> adicionarCredencial(
            @PathVariable Long id, @RequestBody @Valid AssociacaoCredencialRequest body) {
        CredencialResponse resp = service.adicionarCredencial(id, body);
        EntityModel<CredencialResponse> model = EntityModel.of(resp,
                linkTo(methodOn(UsuarioController.class).buscar(id)).withRel("usuario"),
                linkTo(methodOn(UsuarioController.class).listarCredenciais(id)).withRel("todos-credenciais"),
                Link.of(linkTo(methodOn(UsuarioController.class)
                        .removerCredencial(id, resp.getId())).toUri().toString()).withRel("remover"));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{cid}").buildAndExpand(resp.getId()).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/usuarios/{id}/credenciais/{cid}")
    public ResponseEntity<CredencialResponse> atualizarCredencial(
            @PathVariable Long id, @PathVariable Long cid, @RequestBody CredencialRequest body) {
        return ResponseEntity.ok(service.atualizarCredencial(id, cid, body));
    }

    @DeleteMapping("/usuarios/{id}/credenciais/{cid}")
    public ResponseEntity<Void> removerCredencial(@PathVariable Long id, @PathVariable Long cid) {
        service.removerCredencial(id, cid);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/endereco")
    public ResponseEntity<EnderecoResponse> buscarEndereco(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarEndereco(id));
    }

    @PostMapping("/usuarios/{id}/endereco")
    public ResponseEntity<EnderecoResponse> definirEndereco(
            @PathVariable Long id, @RequestBody @Valid EnderecoRequest body) {
        EnderecoResponse resp = service.definirEndereco(id, body);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(resp);
    }

    @DeleteMapping("/usuarios/{id}/endereco")
    public ResponseEntity<Void> removerEnderecoUsuario(@PathVariable Long id) {
        service.removerEndereco(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/veiculos")
    public ResponseEntity<List<Map<String, Object>>> listarVeiculos(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarVeiculos(id));
    }

    @PostMapping("/usuarios/{id}/veiculos/{veiculoId}")
    public ResponseEntity<Void> associarVeiculo(
            @PathVariable Long id, @PathVariable Long veiculoId) {
        service.associarVeiculo(id, veiculoId);
        return ResponseEntity.created(
                ServletUriComponentsBuilder.fromCurrentRequest().build().toUri()
        ).build();
    }

    @DeleteMapping("/usuarios/{id}/veiculos/{veiculoId}")
    public ResponseEntity<Void> desassociarVeiculo(
            @PathVariable Long id, @PathVariable Long veiculoId) {
        service.desassociarVeiculo(id, veiculoId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/vendas")
    public ResponseEntity<List<Map<String, Object>>> listarVendas(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarVendas(id));
    }

    @PostMapping("/usuarios/{id}/vendas/{vendaId}")
    public ResponseEntity<Void> associarVenda(
            @PathVariable Long id, @PathVariable Long vendaId) {
        service.associarVenda(id, vendaId);
        return ResponseEntity.created(
                ServletUriComponentsBuilder.fromCurrentRequest().build().toUri()
        ).build();
    }

    @DeleteMapping("/usuarios/{id}/vendas/{vendaId}")
    public ResponseEntity<Void> desassociarVenda(
            @PathVariable Long id, @PathVariable Long vendaId) {
        service.desassociarVenda(id, vendaId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/me")
    public ResponseEntity<UsuarioResponse> buscarUsuarioAutenticado(java.security.Principal principal) {
        return ResponseEntity.ok(service.buscarPorNomeUsuario(principal.getName()));
    }

    @PutMapping("/usuarios/{id}/empresa/{empresaId}")
    public ResponseEntity<Void> definirEmpresa(
            @PathVariable Long id, @PathVariable Long empresaId) {
        service.definirEmpresa(id, empresaId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/usuarios/{id}/empresa")
    public ResponseEntity<Void> removerEmpresa(@PathVariable Long id) {
        service.definirEmpresa(id, null);
        return ResponseEntity.noContent().build();
    }
}
