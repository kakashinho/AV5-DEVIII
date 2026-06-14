package com.autobots.catalogoservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ServicoResponse {
    private Long id;
    private String nome;
    private String descricao;
    private BigDecimal valor;
    private LocalDateTime cadastro;
    private Long empresaId;
}
