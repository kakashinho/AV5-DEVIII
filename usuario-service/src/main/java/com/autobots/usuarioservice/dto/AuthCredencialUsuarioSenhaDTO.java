package com.autobots.usuarioservice.dto;

import java.util.Set;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuthCredencialUsuarioSenhaDTO {
    private Long usuarioId;
    private Set<String> perfis;
    private Long credencialId;
    private String nomeUsuario;
    private String senhaHash;
    private boolean inativo;
}
