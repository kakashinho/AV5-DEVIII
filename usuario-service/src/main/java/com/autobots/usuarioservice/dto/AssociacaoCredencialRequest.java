package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssociacaoCredencialRequest {
    @NotNull(message = "credencialId é obrigatório")
    private Long credencialId;
}
