package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssociacaoTelefoneRequest {
    @NotNull(message = "telefoneId é obrigatório")
    private Long telefoneId;
}
