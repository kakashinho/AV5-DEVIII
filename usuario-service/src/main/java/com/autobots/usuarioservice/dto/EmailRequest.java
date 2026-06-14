package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailRequest {
    @NotBlank(message = "Endereço de email é obrigatório")
    private String endereco;
}
