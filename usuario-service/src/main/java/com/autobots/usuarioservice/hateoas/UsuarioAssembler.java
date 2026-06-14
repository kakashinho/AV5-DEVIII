package com.autobots.usuarioservice.hateoas;

import java.util.ArrayList;
import java.util.List;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.usuarioservice.controle.UsuarioController;
import com.autobots.usuarioservice.dto.UsuarioResponse;

@Component
public class UsuarioAssembler
        implements RepresentationModelAssembler<UsuarioResponse, EntityModel<UsuarioResponse>> {

    @Override
    public EntityModel<UsuarioResponse> toModel(UsuarioResponse r) {
        List<Link> links = new ArrayList<>();

        links.add(linkTo(methodOn(UsuarioController.class).buscar(r.getId())).withSelfRel());
        links.add(linkTo(methodOn(UsuarioController.class).listar()).withRel("todos"));
        links.add(linkTo(methodOn(UsuarioController.class).atualizar(r.getId(), null)).withRel("atualizar"));
        links.add(linkTo(methodOn(UsuarioController.class).remover(r.getId())).withRel("remover"));
        links.add(linkTo(methodOn(UsuarioController.class).listarTelefones(r.getId())).withRel("telefones"));
        links.add(linkTo(methodOn(UsuarioController.class).adicionarTelefone(r.getId(), null)).withRel("adicionar-telefone"));
        links.add(linkTo(methodOn(UsuarioController.class).listarEmails(r.getId())).withRel("emails"));
        links.add(linkTo(methodOn(UsuarioController.class).adicionarEmail(r.getId(), null)).withRel("adicionar-email"));
        links.add(linkTo(methodOn(UsuarioController.class).listarDocumentos(r.getId())).withRel("documentos"));
        links.add(linkTo(methodOn(UsuarioController.class).adicionarDocumento(r.getId(), null)).withRel("adicionar-documento"));
        links.add(linkTo(methodOn(UsuarioController.class).listarCredenciais(r.getId())).withRel("credenciais"));
        links.add(linkTo(methodOn(UsuarioController.class).adicionarCredencial(r.getId(), null)).withRel("adicionar-credencial"));
        links.add(linkTo(methodOn(UsuarioController.class).buscarEndereco(r.getId())).withRel("endereco"));
        links.add(linkTo(methodOn(UsuarioController.class).definirEndereco(r.getId(), null)).withRel("definir-endereco"));
        links.add(linkTo(methodOn(UsuarioController.class).listarVeiculos(r.getId())).withRel("veiculos"));
        links.add(linkTo(methodOn(UsuarioController.class).listarVendas(r.getId())).withRel("vendas"));

        if (r.getEmpresaId() != null) {
            String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
            links.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()).withRel("empresa"));
        }

        return EntityModel.of(r, links);
    }

    @Override
    public CollectionModel<EntityModel<UsuarioResponse>> toCollectionModel(
            Iterable<? extends UsuarioResponse> lista) {
        CollectionModel<EntityModel<UsuarioResponse>> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(UsuarioController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(UsuarioController.class).criar(null)).withRel("criar"));
        return col;
    }
}
