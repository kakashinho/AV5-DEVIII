package com.autobots.catalogoservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EstoqueRequest {
    @NotNull(message = "Quantidade é obrigatória")
    @Min(value = 1, message = "Quantidade deve ser ao menos 1")
    private Integer quantidade;

    @NotNull(message = "Operação é obrigatória")
    private String operacao;
}
