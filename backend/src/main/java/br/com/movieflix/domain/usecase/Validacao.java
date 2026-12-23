package br.com.movieflix.domain.usecase;

import br.com.movieflix.domain.exception.CampoInvalidoException;

final class Validacao {
    private Validacao() {
    }

    static void texto(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank() || valor.length() > maximo) {
            throw new CampoInvalidoException(campo + " inválido");
        }
    }

    static void intervalo(Integer valor, int minimo, int maximo, String campo) {
        if (valor == null || valor < minimo || valor > maximo) {
            throw new CampoInvalidoException(campo + " inválido");
        }
    }
}
