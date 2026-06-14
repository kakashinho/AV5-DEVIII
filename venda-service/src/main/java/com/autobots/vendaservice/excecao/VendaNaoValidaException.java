package com.autobots.vendaservice.excecao;

import java.util.List;

public class VendaNaoValidaException extends RuntimeException {

    private final List<ErroDeCampo> erros;

    public VendaNaoValidaException(List<ErroDeCampo> erros) {
        super("A venda contém erros de validação.");
        this.erros = erros;
    }

    public List<ErroDeCampo> getErros() {
        return erros;
    }
}
