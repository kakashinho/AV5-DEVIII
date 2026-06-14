package com.autobots.empresaservice.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmpresaResponse {
    private Long id;
    private String razaoSocial;
    private String nomeFantasia;
    private LocalDateTime cadastro;
    private long totalUsuarios;
    private long totalMercadorias;
    private long totalServicos;
    private long totalVendas;
}
