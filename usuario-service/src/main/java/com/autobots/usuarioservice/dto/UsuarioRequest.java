package com.autobots.usuarioservice.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.autobots.usuarioservice.enumeracao.PerfilUsuario;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioRequest {
    @NotBlank(message = "Nome é obrigatório")
    private String nome;
    private String nomeSocial;
    @NotNull(message = "Perfis são obrigatórios")
    @Size(min = 1, message = "Informe ao menos um perfil")
    private Set<PerfilUsuario> perfis;
    private Long empresaId;
    private Long enderecoId;
}
