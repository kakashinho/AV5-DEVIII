package com.autobots.usuarioservice.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.autobots.usuarioservice.enumeracao.TipoDocumento;

@DisplayName("DocumentoUtil — normalização e validação (regras 36-40)")
class DocumentoUtilTest {

    @Nested
    @DisplayName("normalizar()")
    class Normalizar {

        @Test
        void removepontos() {
            assertThat(DocumentoUtil.normalizar("123.456.789-00")).isEqualTo("1234567890");
        }

        @Test
        void removeTracos() {
            assertThat(DocumentoUtil.normalizar("123-456")).isEqualTo("123456");
        }

        @Test
        void removeBarra() {
            assertThat(DocumentoUtil.normalizar("12/345")).isEqualTo("12345");
        }

        @Test
        void removeEspacos() {
            assertThat(DocumentoUtil.normalizar("123 456")).isEqualTo("123456");
        }

        @Test
        void removeCombinado() {
            assertThat(DocumentoUtil.normalizar("12.345.678/0001-90"))
                .isEqualTo("12345678000190");
        }

        @Test
        void naoAlteraAlfanumericoSemSeparadores() {
            assertThat(DocumentoUtil.normalizar("MG12345")).isEqualTo("MG12345");
        }

        @Test
        void nullRetornaNull() {
            assertThat(DocumentoUtil.normalizar(null)).isNull();
        }

        @Test
        void stringVaziaRetornaVazia() {
            assertThat(DocumentoUtil.normalizar("")).isEqualTo("");
        }
    }

    @Nested
    @DisplayName("validarNumero() — CPF (exatamente 11 dígitos)")
    class ValidarCpf {

        @Test
        void cpfValidoExato() {
            DocumentoUtil.validarNumero(TipoDocumento.CPF, "12345678901");
        }

        @Test
        void cpfComFormatacaoAposNormalizacao() {
            String normalizado = DocumentoUtil.normalizar("123.456.789-01");
            DocumentoUtil.validarNumero(TipoDocumento.CPF, normalizado);
        }

        @ParameterizedTest
        @ValueSource(strings = {"1234567890", "123456789012", "1234567890A", ""})
        void cpfInvalidoLancaExcecao(String numero) {
            assertThatThrownBy(() -> DocumentoUtil.validarNumero(TipoDocumento.CPF, numero))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CPF");
        }
    }

    @Nested
    @DisplayName("validarNumero() — CNPJ (exatamente 14 dígitos)")
    class ValidarCnpj {

        @Test
        void cnpjValidoExato() {
            DocumentoUtil.validarNumero(TipoDocumento.CNPJ, "12345678000190");
        }

        @Test
        void cnpjFormatadoAposNormalizacao() {
            String normalizado = DocumentoUtil.normalizar("12.345.678/0001-90");
            DocumentoUtil.validarNumero(TipoDocumento.CNPJ, normalizado);
        }

        @ParameterizedTest
        @ValueSource(strings = {"1234567800019", "123456780001901", "12345678000A90"})
        void cnpjInvalidoLancaExcecao(String numero) {
            assertThatThrownBy(() -> DocumentoUtil.validarNumero(TipoDocumento.CNPJ, numero))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CNPJ");
        }
    }

    @Nested
    @DisplayName("validarNumero() — CNH (exatamente 11 dígitos)")
    class ValidarCnh {

        @Test
        void cnhValidaExata() {
            DocumentoUtil.validarNumero(TipoDocumento.CNH, "12345678901");
        }

        @ParameterizedTest
        @ValueSource(strings = {"1234567890", "123456789012", "1234567890A"})
        void cnhInvalidaLancaExcecao(String numero) {
            assertThatThrownBy(() -> DocumentoUtil.validarNumero(TipoDocumento.CNH, numero))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CNH");
        }
    }

    @Nested
    @DisplayName("validarNumero() — RG (mínimo 5 alfanuméricos)")
    class ValidarRg {

        @Test
        void rgValido5Chars() {
            DocumentoUtil.validarNumero(TipoDocumento.RG, "MG123");
        }

        @Test
        void rgValidoApenasDigitos() {
            DocumentoUtil.validarNumero(TipoDocumento.RG, "1234567");
        }

        @Test
        void rgValidoMisto() {
            DocumentoUtil.validarNumero(TipoDocumento.RG, "MG12345");
        }

        @ParameterizedTest
        @ValueSource(strings = {"123", "MG1", "AB"})
        void rgCurtoLancaExcecao(String numero) {
            assertThatThrownBy(() -> DocumentoUtil.validarNumero(TipoDocumento.RG, numero))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("RG");
        }
    }

    @Nested
    @DisplayName("validarNumero() — PASSAPORTE (mínimo 5 alfanuméricos)")
    class ValidarPassaporte {

        @Test
        void passaporteValido() {
            DocumentoUtil.validarNumero(TipoDocumento.PASSAPORTE, "AB12345");
        }

        @Test
        void passaporteCurtoLancaExcecao() {
            assertThatThrownBy(() -> DocumentoUtil.validarNumero(TipoDocumento.PASSAPORTE, "AB1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PASSAPORTE");
        }
    }

    @Test
    @DisplayName("validarNumero() com tipo null não lança exceção")
    void tipoNullNaoLancaExcecao() {
        DocumentoUtil.validarNumero(null, "12345678901");
    }

    @Test
    @DisplayName("validarNumero() com numero null não lança exceção")
    void numeroNullNaoLancaExcecao() {
        DocumentoUtil.validarNumero(TipoDocumento.CPF, null);
    }
}
