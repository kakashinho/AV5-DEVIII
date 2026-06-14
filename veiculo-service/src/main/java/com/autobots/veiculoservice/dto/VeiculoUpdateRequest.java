package com.autobots.veiculoservice.dto;

import com.autobots.veiculoservice.enumeracao.TipoVeiculo;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VeiculoUpdateRequest {
    private TipoVeiculo tipo;
    private String modelo;
    private String placa;
}
