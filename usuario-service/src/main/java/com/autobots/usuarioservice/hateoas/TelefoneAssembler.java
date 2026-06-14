package com.autobots.usuarioservice.hateoas;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.autobots.usuarioservice.controle.TelefoneController;
import com.autobots.usuarioservice.entidade.Telefone;

@Component
public class TelefoneAssembler
        implements RepresentationModelAssembler<Telefone, EntityModel<Telefone>> {

    @Override
    public EntityModel<Telefone> toModel(Telefone t) {
        return EntityModel.of(t,
                linkTo(methodOn(TelefoneController.class).buscar(t.getId())).withSelfRel(),
                linkTo(methodOn(TelefoneController.class).listar()).withRel("todos"),
                linkTo(methodOn(TelefoneController.class).atualizar(t.getId(), null)).withRel("atualizar"),
                linkTo(methodOn(TelefoneController.class).remover(t.getId())).withRel("remover"));
    }

    @Override
    public CollectionModel<EntityModel<Telefone>> toCollectionModel(Iterable<? extends Telefone> entities) {
        CollectionModel<EntityModel<Telefone>> col =
                RepresentationModelAssembler.super.toCollectionModel(entities);
        col.add(linkTo(methodOn(TelefoneController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(TelefoneController.class).criar(null)).withRel("criar"));
        return col;
    }
}
