package com.autobots.empresaservice.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmpresaRequest {
    @NotBlank(message = "Razão social é obrigatória")
    private String razaoSocial;
    private String nomeFantasia;
    @Valid
    private List<TelefoneRequest> telefones;
    @Valid
    private EnderecoRequest endereco;
}
