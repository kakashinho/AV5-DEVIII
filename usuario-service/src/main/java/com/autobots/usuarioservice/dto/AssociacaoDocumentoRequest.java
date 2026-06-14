package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssociacaoDocumentoRequest {
    @NotNull(message = "documentoId é obrigatório")
    private Long documentoId;
}
