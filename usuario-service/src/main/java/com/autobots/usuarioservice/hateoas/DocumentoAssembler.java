package com.autobots.usuarioservice.hateoas;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.autobots.usuarioservice.controle.DocumentoController;
import com.autobots.usuarioservice.entidade.Documento;

@Component
public class DocumentoAssembler
        implements RepresentationModelAssembler<Documento, EntityModel<Documento>> {

    @Override
    public EntityModel<Documento> toModel(Documento d) {
        return EntityModel.of(d,
                linkTo(methodOn(DocumentoController.class).buscar(d.getId())).withSelfRel(),
                linkTo(methodOn(DocumentoController.class).listar()).withRel("todos"),
                linkTo(methodOn(DocumentoController.class).atualizar(d.getId(), null)).withRel("atualizar"),
                linkTo(methodOn(DocumentoController.class).remover(d.getId())).withRel("remover"));
    }

    @Override
    public CollectionModel<EntityModel<Documento>> toCollectionModel(Iterable<? extends Documento> entities) {
        CollectionModel<EntityModel<Documento>> col =
                RepresentationModelAssembler.super.toCollectionModel(entities);
        col.add(linkTo(methodOn(DocumentoController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(DocumentoController.class).criar(null)).withRel("criar"));
        return col;
    }
}
