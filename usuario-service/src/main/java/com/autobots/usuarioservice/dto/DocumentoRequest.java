package com.autobots.usuarioservice.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.autobots.usuarioservice.enumeracao.TipoDocumento;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentoRequest {
    @NotNull(message = "Tipo de documento é obrigatório")
    private TipoDocumento tipo;
    @NotBlank(message = "Número do documento é obrigatório")
    private String numero;
    @NotNull(message = "Data de emissão é obrigatória")
    private LocalDate dataEmissao;
}
