package com.autobots.vendaservice.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ItemServicoDto {
    private Long servicoId;
    private String servicoNomeSnapshot;
    private BigDecimal precoSnapshot;
}
