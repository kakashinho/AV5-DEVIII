package com.autobots.usuarioservice.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TelefoneResponse {
    private Long id;
    private String ddd;
    private String numero;
}
