package com.autobots.empresaservice.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EnderecoRequest {
    @NotBlank(message = "Estado é obrigatório")
    private String estado;
    @NotBlank(message = "Cidade é obrigatória")
    private String cidade;
    private String bairro;
    @NotBlank(message = "Rua é obrigatória")
    private String rua;
    @NotBlank(message = "Número é obrigatório")
    private String numero;
    @NotBlank(message = "Código postal é obrigatório")
    private String codigoPostal;
    private String informacoesAdicionais;
}
