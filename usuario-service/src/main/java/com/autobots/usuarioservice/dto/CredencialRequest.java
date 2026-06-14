package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CredencialRequest {
    @NotBlank(message = "Tipo de credencial é obrigatório (USUARIO_SENHA ou CODIGO_BARRA)")
    private String tipo;
    private String nomeUsuario;
    private String senha;
    private Long codigo;
    private Boolean inativo;
}
