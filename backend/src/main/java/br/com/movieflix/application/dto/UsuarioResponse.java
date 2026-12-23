package br.com.movieflix.application.dto;

import br.com.movieflix.domain.entity.Usuario;

public record UsuarioResponse(Long id, String nome, String email, String pais, Integer idade) {
    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(usuario.id(), usuario.nome(), usuario.email(), usuario.pais(), usuario.idade());
    }
}
