package com.autobots.usuarioservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssociacaoEmailRequest {
    @NotNull(message = "emailId é obrigatório")
    private Long emailId;
}
