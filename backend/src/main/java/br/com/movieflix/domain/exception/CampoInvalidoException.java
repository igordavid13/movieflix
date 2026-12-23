package br.com.movieflix.domain.exception;

public class CampoInvalidoException extends IllegalArgumentException {
    public CampoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
