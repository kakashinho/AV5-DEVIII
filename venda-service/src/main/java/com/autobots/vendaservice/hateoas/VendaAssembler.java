package com.autobots.vendaservice.hateoas;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.autobots.vendaservice.controle.VendaController;
import com.autobots.vendaservice.dto.VendaResponse;

@Component
public class VendaAssembler
        implements RepresentationModelAssembler<VendaResponse, VendaResponse> {

    @Override
    public VendaResponse toModel(VendaResponse r) {
        r.add(linkTo(methodOn(VendaController.class).buscar(r.getId())).withSelfRel());
        r.add(linkTo(methodOn(VendaController.class).listar(null, null)).withRel("todas"));
        r.add(linkTo(methodOn(VendaController.class).atualizar(r.getId(), null)).withRel("atualizar"));
        r.add(linkTo(methodOn(VendaController.class).remover(r.getId())).withRel("remover"));

        String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        if (r.getClienteId() != null)
            r.add(Link.of(base + "/api/usuarios/" + r.getClienteId()).withRel("cliente"));
        if (r.getFuncionarioId() != null)
            r.add(Link.of(base + "/api/usuarios/" + r.getFuncionarioId()).withRel("funcionario"));
        if (r.getVeiculoId() != null)
            r.add(Link.of(base + "/api/veiculos/" + r.getVeiculoId()).withRel("veiculo"));
        if (r.getEmpresaId() != null) {
            r.add(Link.of(base + "/api/empresas/" + r.getEmpresaId()).withRel("empresa"));
            r.add(Link.of(base + "/api/empresas/" + r.getEmpresaId() + "/vendas")
                    .withRel("vendas-empresa"));
        }

        return r;
    }

    @Override
    public CollectionModel<VendaResponse> toCollectionModel(
            Iterable<? extends VendaResponse> lista) {
        CollectionModel<VendaResponse> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(VendaController.class).listar(null, null)).withSelfRel());
        col.add(linkTo(methodOn(VendaController.class).criar(null)).withRel("criar"));
        return col;
    }
}
