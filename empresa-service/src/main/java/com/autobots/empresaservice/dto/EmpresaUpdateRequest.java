package com.autobots.empresaservice.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmpresaUpdateRequest {
    private String razaoSocial;
    private String nomeFantasia;
}
