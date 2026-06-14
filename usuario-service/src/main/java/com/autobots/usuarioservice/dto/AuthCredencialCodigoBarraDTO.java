package com.autobots.usuarioservice.dto;

import java.util.Set;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuthCredencialCodigoBarraDTO {
    private Long usuarioId;
    private Set<String> perfis;
    private Long credencialId;
    private long codigo;
    private boolean inativo;
}
