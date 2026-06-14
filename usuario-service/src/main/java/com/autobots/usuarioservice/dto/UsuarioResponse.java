package com.autobots.usuarioservice.dto;

import java.util.List;
import java.util.Set;

import com.autobots.usuarioservice.enumeracao.PerfilUsuario;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UsuarioResponse {
    private Long id;
    private String nome;
    private String nomeSocial;
    private Set<PerfilUsuario> perfis;
    private Long empresaId;

    private List<TelefoneResponse> telefones;
    private List<EmailResponse> emails;
    private List<DocumentoResponse> documentos;
    private EnderecoResponse endereco;
}
