package com.autobots.vendaservice.cliente;

import com.autobots.vendaservice.enumeracao.TipoVeiculo;

public record VeiculoInfo(Long id, String placa, String modelo, TipoVeiculo tipo, Long proprietarioId) {}
