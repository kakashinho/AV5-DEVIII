package com.autobots.usuarioservice.util;

import com.autobots.usuarioservice.enumeracao.TipoDocumento;

public final class DocumentoUtil {

    private DocumentoUtil() {}

    public static String normalizar(String numero) {
        if (numero == null) return null;
        return numero.replaceAll("[.\\-/ ]", "");
    }

    public static void validarNumero(TipoDocumento tipo, String normalizado) {
        if (tipo == null || normalizado == null) return;
        boolean valido = switch (tipo) {
            case CPF        -> normalizado.matches("\\d{11}");
            case CNPJ       -> normalizado.matches("\\d{14}");
            case CNH        -> normalizado.matches("\\d{11}");
            case RG, PASSAPORTE -> normalizado.matches("[a-zA-Z0-9]{5,}");
        };
        if (!valido) {
            throw new IllegalArgumentException(
                "Número inválido para o tipo " + tipo + ": \"" + normalizado + "\"");
        }
    }
}
