package com.autobots.catalogoservice.hateoas;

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

import com.autobots.catalogoservice.controle.ServicoController;
import com.autobots.catalogoservice.dto.ServicoResponse;

@Component
public class ServicoAssembler
        implements RepresentationModelAssembler<ServicoResponse, EntityModel<ServicoResponse>> {

    @Override
    public EntityModel<ServicoResponse> toModel(ServicoResponse r) {
        List<Link> links = new ArrayList<>();
        links.add(linkTo(methodOn(ServicoController.class).buscar(r.getId())).withSelfRel());
        links.add(linkTo(methodOn(ServicoController.class).listar()).withRel("todas"));
        links.add(linkTo(methodOn(ServicoController.class).atualizar(r.getId(), null)).withRel("atualizar"));
        links.add(linkTo(methodOn(ServicoController.class).remover(r.getId())).withRel("remover"));

        if (r.getEmpresaId() != null) {
            String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
            links.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()).withRel("empresa"));
            links.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()
                    + "/servicos/" + r.getId()).withRel("desassociar"));
        }

        return EntityModel.of(r, links);
    }

    @Override
    public CollectionModel<EntityModel<ServicoResponse>> toCollectionModel(
            Iterable<? extends ServicoResponse> lista) {
        CollectionModel<EntityModel<ServicoResponse>> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(ServicoController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(ServicoController.class).criar(null)).withRel("criar"));
        return col;
    }
}
