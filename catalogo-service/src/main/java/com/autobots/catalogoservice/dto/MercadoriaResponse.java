package com.autobots.catalogoservice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MercadoriaResponse {
    private Long id;
    private String nome;
    private String descricao;
    private BigDecimal valor;
    private long quantidadeEstoque;
    private boolean disponivel;
    private LocalDate validade;
    private LocalDate fabricacao;
    private LocalDateTime cadastro;
    private Long empresaId;
}
