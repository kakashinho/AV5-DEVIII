package com.autobots.usuarioservice.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;

import com.autobots.usuarioservice.enumeracao.PerfilUsuario;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioUpdateRequest {
    @NotBlank(message = "Nome é obrigatório")
    private String nome;
    private String nomeSocial;
    private Set<PerfilUsuario> perfis;
    private Long empresaId;
    private Long enderecoId;
}
