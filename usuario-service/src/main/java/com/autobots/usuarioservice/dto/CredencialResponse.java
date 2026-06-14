package com.autobots.usuarioservice.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CredencialResponse {
    private Long id;
    private String tipo;
    private String nomeUsuario;
    private LocalDateTime criacao;
    private LocalDateTime ultimoAcesso;
    private boolean inativo;
}
