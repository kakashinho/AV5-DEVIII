package com.autobots.catalogoservice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MercadoriaRequest {
    @NotBlank(message = "Nome é obrigatório")
    private String nome;

    @NotBlank(message = "Descrição é obrigatória")
    private String descricao;

    @NotNull(message = "Valor é obrigatório")
    @Positive(message = "Valor deve ser positivo")
    private BigDecimal valor;

    @PositiveOrZero(message = "Quantidade não pode ser negativa")
    private long quantidadeEstoque;

    @NotNull(message = "Data de validade é obrigatória")
    private LocalDate validade;

    @NotNull(message = "Data de fabricação é obrigatória")
    private LocalDate fabricacao;

    private Long empresaId;
}
