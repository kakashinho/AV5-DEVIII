package com.autobots.veiculoservice.dto;

import org.springframework.hateoas.RepresentationModel;

import com.autobots.veiculoservice.enumeracao.TipoVeiculo;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VeiculoResponse extends RepresentationModel<VeiculoResponse> {
    private Long id;
    private TipoVeiculo tipo;
    private String modelo;
    private String placa;
    private Long proprietarioId;
    private String proprietarioNome;
}
