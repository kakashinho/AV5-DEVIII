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

import com.autobots.catalogoservice.controle.MercadoriaController;
import com.autobots.catalogoservice.dto.MercadoriaResponse;

@Component
public class MercadoriaAssembler
        implements RepresentationModelAssembler<MercadoriaResponse, EntityModel<MercadoriaResponse>> {

    @Override
    public EntityModel<MercadoriaResponse> toModel(MercadoriaResponse r) {
        List<Link> links = new ArrayList<>();
        links.add(linkTo(methodOn(MercadoriaController.class).buscar(r.getId())).withSelfRel());
        links.add(linkTo(methodOn(MercadoriaController.class).listar()).withRel("todas"));
        links.add(linkTo(methodOn(MercadoriaController.class).atualizar(r.getId(), null)).withRel("atualizar"));
        links.add(linkTo(methodOn(MercadoriaController.class).remover(r.getId())).withRel("remover"));

        String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        links.add(Link.of(base + "/api/mercadorias/" + r.getId() + "/estoque").withRel("ajustar-estoque"));

        if (r.getEmpresaId() != null) {
            links.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()).withRel("empresa"));
            links.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()
                    + "/mercadorias/" + r.getId()).withRel("desassociar"));
        }

        return EntityModel.of(r, links);
    }

    @Override
    public CollectionModel<EntityModel<MercadoriaResponse>> toCollectionModel(
            Iterable<? extends MercadoriaResponse> lista) {
        CollectionModel<EntityModel<MercadoriaResponse>> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(MercadoriaController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(MercadoriaController.class).criar(null)).withRel("criar"));
        return col;
    }
}
