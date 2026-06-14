package com.autobots.authservice.dto;

import java.util.Set;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CredencialCodigoBarraDTO {
    private Long usuarioId;
    private Set<String> perfis;
    private Long credencialId;
    private long codigo;
    private boolean inativo;
}
