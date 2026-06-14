package com.autobots.empresaservice.hateoas;

import java.util.ArrayList;
import java.util.List;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import org.springframework.stereotype.Component;

import com.autobots.empresaservice.controle.EmpresaController;
import com.autobots.empresaservice.dto.EmpresaResponse;

@Component
public class EmpresaAssembler
        implements RepresentationModelAssembler<EmpresaResponse, EntityModel<EmpresaResponse>> {

    @Override
    public EntityModel<EmpresaResponse> toModel(EmpresaResponse r) {
        List<Link> links = new ArrayList<>();
        links.add(linkTo(methodOn(EmpresaController.class).buscar(r.getId())).withSelfRel());
        links.add(linkTo(methodOn(EmpresaController.class).listar()).withRel("todas"));
        links.add(linkTo(methodOn(EmpresaController.class).atualizar(r.getId(), null)).withRel("editar"));
        links.add(linkTo(methodOn(EmpresaController.class).remover(r.getId())).withRel("remover"));
        links.add(linkTo(methodOn(EmpresaController.class).associarTelefone(r.getId(), 0L)).withRel("associar-telefone"));
        links.add(linkTo(methodOn(EmpresaController.class).removerTelefone(r.getId(), 0L)).withRel("desassociar-telefone"));
        links.add(linkTo(methodOn(EmpresaController.class).removerEndereco(r.getId())).withRel("remover-endereco"));
        links.add(linkTo(methodOn(EmpresaController.class).listarUsuarios(r.getId(), null)).withRel("usuarios"));
        links.add(linkTo(methodOn(EmpresaController.class).associarUsuario(r.getId(), 0L)).withRel("associar-usuario"));
        links.add(linkTo(methodOn(EmpresaController.class).listarUsuarios(r.getId(), "ROLE_CLIENTE")).withRel("clientes"));
        links.add(linkTo(methodOn(EmpresaController.class).listarUsuarios(r.getId(), "ROLE_VENDEDOR")).withRel("funcionarios"));
        String base = linkTo(methodOn(EmpresaController.class).buscar(r.getId())).toUri().toString();
        links.add(Link.of(base + "/mercadorias").withRel("mercadorias"));
        links.add(Link.of(base + "/mercadorias").withRel("criar-mercadoria"));
        links.add(Link.of(base + "/servicos").withRel("servicos"));
        links.add(Link.of(base + "/servicos").withRel("criar-servico"));
        links.add(Link.of(base + "/vendas").withRel("vendas"));
        links.add(Link.of(base + "/vendas").withRel("criar-venda"));

        return EntityModel.of(r, links);
    }

    @Override
    public CollectionModel<EntityModel<EmpresaResponse>> toCollectionModel(
            Iterable<? extends EmpresaResponse> lista) {
        CollectionModel<EntityModel<EmpresaResponse>> col =
                RepresentationModelAssembler.super.toCollectionModel(lista);
        col.add(linkTo(methodOn(EmpresaController.class).listar()).withSelfRel());
        col.add(linkTo(methodOn(EmpresaController.class).criar(null)).withRel("criar"));
        return col;
    }
}
