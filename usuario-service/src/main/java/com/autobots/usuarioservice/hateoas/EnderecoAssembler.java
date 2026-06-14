package com.autobots.usuarioservice.hateoas;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.autobots.usuarioservice.controle.EnderecoController;
import com.autobots.usuarioservice.entidade.Endereco;

@Component
public class EnderecoAssembler
        implements RepresentationModelAssembler<Endereco, EntityModel<Endereco>> {

    @Override
    public EntityModel<Endereco> toModel(Endereco e) {
        return EntityModel.of(e,
                linkTo(methodOn(EnderecoController.class).buscar(e.getId())).withSelfRel(),
                linkTo(methodOn(EnderecoController.class).listar()).withRel("todos"),
                linkTo(methodOn(EnderecoController.class).atualizar(e.getId(), null)).withRel("atualizar"),
                linkTo(methodOn(EnderecoController.class).remover(e.getId())).withRel("remover"));
    }

    @Override
    public CollectionModel<EntityModel<Endereco>> toCollectionModel(Iterable<? extends Endereco> entities) {
        CollectionModel<EntityModel<Endereco>> col =
                RepresentationModelAssembler.super.toCollectionModel(entities);
        col.add(linkTo(methodOn(EnderecoController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(EnderecoController.class).criar(null)).withRel("criar"));
        return col;
    }
}
