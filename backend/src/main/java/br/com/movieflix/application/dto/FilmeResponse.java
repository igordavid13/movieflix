package br.com.movieflix.application.dto;

import br.com.movieflix.domain.entity.Filme;

public record FilmeResponse(Long id, String titulo, String genero, Integer ano) {
    public static FilmeResponse from(Filme filme) {
        return new FilmeResponse(filme.id(), filme.titulo(), filme.genero(), filme.ano());
    }
}
