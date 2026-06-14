package com.autobots.usuarioservice.dto;

import java.time.LocalDate;

import com.autobots.usuarioservice.enumeracao.TipoDocumento;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentoResponse {
    private Long id;
    private TipoDocumento tipo;
    private String numero;
    private LocalDate dataEmissao;
}
