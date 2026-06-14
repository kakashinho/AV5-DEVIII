package com.autobots.veiculoservice.hateoas;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.veiculoservice.controle.VeiculoController;
import com.autobots.veiculoservice.dto.VeiculoResponse;

@Component
public class VeiculoAssembler
        implements RepresentationModelAssembler<VeiculoResponse, VeiculoResponse> {

    @Override
    public VeiculoResponse toModel(VeiculoResponse r) {
        r.add(linkTo(methodOn(VeiculoController.class).buscar(r.getId())).withSelfRel());
        r.add(linkTo(methodOn(VeiculoController.class).listar(null)).withRel("veiculos"));
        r.add(linkTo(methodOn(VeiculoController.class).atualizar(r.getId(), null)).withRel("put:atualizar"));
        r.add(linkTo(methodOn(VeiculoController.class).remover(r.getId())).withRel("delete:remover"));

        if (r.getProprietarioId() != null) {
            String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
            r.add(Link.of(base + "/api/usuarios/" + r.getProprietarioId())
                    .withRel("proprietario"));
            r.add(Link.of(base + "/api/usuarios/" + r.getProprietarioId()
                    + "/veiculos/" + r.getId()).withRel("delete:remover-associacao"));
        }

        return r;
    }

    @Override
    public CollectionModel<VeiculoResponse> toCollectionModel(
            Iterable<? extends VeiculoResponse> lista) {
        CollectionModel<VeiculoResponse> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(VeiculoController.class).listar(null)).withSelfRel());
        col.add(linkTo(methodOn(VeiculoController.class).criar(null)).withRel("criar"));
        return col;
    }
}
