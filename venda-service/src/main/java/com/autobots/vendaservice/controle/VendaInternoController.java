package com.autobots.vendaservice.controle;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.vendaservice.repositorio.RepositorioVenda;

@RestController
@RequestMapping("/api/vendas/interno")
public class VendaInternoController {

    private final RepositorioVenda repositorio;

    public VendaInternoController(RepositorioVenda repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping("/existe")
    public ResponseEntity<Map<String, Boolean>> existe(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long funcionarioId,
            @RequestParam(required = false) Long mercadoriaId,
            @RequestParam(required = false) Long servicoId,
            @RequestParam(required = false) Long veiculoId,
            @RequestParam(required = false) Long empresaId) {
        boolean existe = false;
        if (clienteId != null)      existe = repositorio.existsByClienteId(clienteId);
        else if (funcionarioId != null)  existe = repositorio.existsByFuncionarioId(funcionarioId);
        else if (mercadoriaId != null)   existe = repositorio.existsByItensMercadoriaId(mercadoriaId);
        else if (servicoId != null)      existe = repositorio.existsByServicosServicoId(servicoId);
        else if (veiculoId != null)      existe = repositorio.existsByVeiculoId(veiculoId);
        else if (empresaId != null)      existe = repositorio.existsByEmpresaId(empresaId);
        return ResponseEntity.ok(Map.of("existe", existe));
    }
}
