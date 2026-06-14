package com.autobots.empresaservice.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TelefoneRequest {
    @NotBlank(message = "DDD é obrigatório")
    private String ddd;
    @NotBlank(message = "Número é obrigatório")
    private String numero;
}
