package com.autobots.usuarioservice.hateoas;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.autobots.usuarioservice.controle.EmailController;
import com.autobots.usuarioservice.entidade.Email;

@Component
public class EmailAssembler
        implements RepresentationModelAssembler<Email, EntityModel<Email>> {

    @Override
    public EntityModel<Email> toModel(Email e) {
        return EntityModel.of(e,
                linkTo(methodOn(EmailController.class).buscar(e.getId())).withSelfRel(),
                linkTo(methodOn(EmailController.class).listar()).withRel("todos"),
                linkTo(methodOn(EmailController.class).atualizar(e.getId(), null)).withRel("atualizar"),
                linkTo(methodOn(EmailController.class).remover(e.getId())).withRel("remover"));
    }

    @Override
    public CollectionModel<EntityModel<Email>> toCollectionModel(Iterable<? extends Email> entities) {
        CollectionModel<EntityModel<Email>> col =
                RepresentationModelAssembler.super.toCollectionModel(entities);
        col.add(linkTo(methodOn(EmailController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(EmailController.class).criar(null)).withRel("criar"));
        return col;
    }
}
