package com.autobots.vendaservice.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ItemVendaDto {
    private Long mercadoriaId;
    private String mercadoriaNomeSnapshot;
    private BigDecimal precoUnitarioSnapshot;
    private int quantidade;
    private BigDecimal subtotal;
}
