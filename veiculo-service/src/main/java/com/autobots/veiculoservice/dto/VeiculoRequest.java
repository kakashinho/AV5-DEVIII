package com.autobots.veiculoservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.autobots.veiculoservice.enumeracao.TipoVeiculo;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VeiculoRequest {
    @NotNull(message = "Tipo é obrigatório")
    private TipoVeiculo tipo;

    @NotBlank(message = "Modelo é obrigatório")
    private String modelo;

    @NotBlank(message = "Placa é obrigatória")
    private String placa;

    private Long proprietarioId;
}
