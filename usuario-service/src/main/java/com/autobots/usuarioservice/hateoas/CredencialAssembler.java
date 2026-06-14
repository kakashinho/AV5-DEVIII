package com.autobots.usuarioservice.hateoas;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.autobots.usuarioservice.controle.CredencialController;
import com.autobots.usuarioservice.dto.CredencialResponse;

@Component
public class CredencialAssembler
        implements RepresentationModelAssembler<CredencialResponse, EntityModel<CredencialResponse>> {

    @Override
    public EntityModel<CredencialResponse> toModel(CredencialResponse c) {
        return EntityModel.of(c,
                linkTo(methodOn(CredencialController.class).buscar(c.getId())).withSelfRel(),
                linkTo(methodOn(CredencialController.class).listar()).withRel("todas"),
                linkTo(methodOn(CredencialController.class).atualizar(c.getId(), null)).withRel("atualizar"),
                linkTo(methodOn(CredencialController.class).remover(c.getId())).withRel("remover"));
    }

    @Override
    public CollectionModel<EntityModel<CredencialResponse>> toCollectionModel(
            Iterable<? extends CredencialResponse> entities) {
        CollectionModel<EntityModel<CredencialResponse>> col =
                RepresentationModelAssembler.super.toCollectionModel(entities);
        col.add(linkTo(methodOn(CredencialController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(CredencialController.class).criar(null)).withRel("criar"));
        return col;
    }
}
