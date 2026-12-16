package br.edu.ifrn.chamados.mapper;

import org.mapstruct.Named;

import java.util.Locale;

public final class TextoMapper {

    private TextoMapper() {
    }

    @Named("removerEspacos")
    public static String removerEspacos(String texto) {
        return texto == null ? null : texto.trim();
    }

    @Named("normalizarEmail")
    public static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @Named("normalizarSigla")
    public static String normalizarSigla(String sigla) {
        return sigla == null ? null : sigla.trim().toUpperCase(Locale.ROOT);
    }
}
