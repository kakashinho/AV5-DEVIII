package com.autobots.vendaservice.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.autobots.vendaservice.enumeracao.StatusVenda;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VendaRequest {
    @NotBlank(message = "Identificação é obrigatória")
    private String identificacao;

    private StatusVenda status;

    @NotNull(message = "Cliente é obrigatório")
    private Long clienteId;

    private Long funcionarioId;

    private Long veiculoId;

    private Long empresaId;

    private List<ItemVendaDto> itens;
    private List<ItemServicoDto> servicos;
}
